-- =============================================================================
-- SAKINAH — Aplikasi Ta'aruf & Biro Jodoh Islami Multi-User
-- Skema Database PostgreSQL + Row-Level Security (RLS) + Trigger + Realtime
-- Termasuk dukungan peran Super Admin untuk melihat & mengelola seluruh peserta.
-- Jalankan seluruh skrip ini melalui Supabase SQL Editor.
-- =============================================================================

create extension if not exists pgcrypto;

-- -----------------------------------------------------------------------------
-- 1. TABEL UTAMA
-- -----------------------------------------------------------------------------

create table if not exists public.profiles (
    id uuid primary key references auth.users(id) on delete cascade,
    name text not null check (char_length(trim(name)) >= 2 and char_length(name) <= 80),
    role text not null default 'user' check (role in ('user', 'super_admin')),
    gender text not null check (gender in ('ikhwan', 'akhwat')),
    age integer not null check (age >= 18 and age <= 60),
    city text not null check (char_length(trim(city)) >= 2),
    job text not null default '',
    bio text not null default '',
    interests text[] not null default '{}',
    ciri_karakter jsonb not null default '{}'::jsonb,
    quran_detail jsonb not null default '{}'::jsonb,
    biodata jsonb not null default '{}'::jsonb,
    qa_agama jsonb not null default '{}'::jsonb,
    qa_nikah jsonb not null default '{}'::jsonb,
    last_active_at timestamptz not null default now(),
    is_verified boolean not null default false,
    is_active boolean not null default true,
    hide_full_name_until_match boolean not null default false,
    plan_tier text not null default 'free' check (plan_tier in ('free', 'member_50', 'member_100', 'member', 'vip')),
    chat_warning_count integer not null default 0 check (chat_warning_count >= 0),
    is_chat_blocked boolean not null default false,
    chat_blocked_reason text not null default '',
    photo_url text not null default '',
    has_wali_contact boolean not null default false,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Pastikan kolom role, moderasi chat, foto & status wali tersedia bila tabel sudah dibuat sebelumnya
alter table public.profiles
    add column if not exists role text not null default 'user'
    check (role in ('user', 'super_admin'));

alter table public.profiles
    add column if not exists chat_warning_count integer not null default 0;

alter table public.profiles
    add column if not exists is_chat_blocked boolean not null default false;

alter table public.profiles
    add column if not exists chat_blocked_reason text not null default '';

alter table public.profiles
    add column if not exists photo_url text not null default '';

alter table public.profiles
    add column if not exists has_wali_contact boolean not null default false;

create table if not exists public.likes (
    id uuid primary key default gen_random_uuid(),
    from_user_id uuid not null references public.profiles(id) on delete cascade,
    to_user_id uuid not null references public.profiles(id) on delete cascade,
    created_at timestamptz not null default now(),
    constraint likes_no_self check (from_user_id <> to_user_id),
    constraint likes_unique_pair unique (from_user_id, to_user_id)
);

create table if not exists public.messages (
    id uuid primary key default gen_random_uuid(),
    sender_id uuid not null references public.profiles(id) on delete cascade,
    receiver_id uuid not null references public.profiles(id) on delete cascade,
    content text not null check (char_length(trim(content)) > 0 and char_length(content) <= 2000),
    created_at timestamptz not null default now(),
    constraint messages_no_self check (sender_id <> receiver_id)
);

create table if not exists public.private_notes (
    id uuid primary key default gen_random_uuid(),
    owner_id uuid not null references public.profiles(id) on delete cascade,
    target_user_id uuid not null references public.profiles(id) on delete cascade,
    stage text not null default 'Perkenalan' check (
        stage in (
            'Perkenalan',
            'Tukar CV',
            'Musyawarah Keluarga',
            'Nadzor',
            'Khitbah',
            'Siap Akad'
        )
    ),
    note text not null default '',
    updated_at timestamptz not null default now(),
    constraint private_notes_no_self check (owner_id <> target_user_id),
    constraint private_notes_unique_owner_target unique (owner_id, target_user_id)
);

create table if not exists public.blocks (
    id uuid primary key default gen_random_uuid(),
    blocker_id uuid not null references public.profiles(id) on delete cascade,
    blocked_id uuid not null references public.profiles(id) on delete cascade,
    created_at timestamptz not null default now(),
    constraint blocks_no_self check (blocker_id <> blocked_id),
    constraint blocks_unique_pair unique (blocker_id, blocked_id)
);

create table if not exists public.reports (
    id uuid primary key default gen_random_uuid(),
    reporter_id uuid not null references public.profiles(id) on delete cascade,
    reported_id uuid not null references public.profiles(id) on delete cascade,
    reason text not null check (char_length(trim(reason)) >= 3),
    details text not null default '',
    status text not null default 'pending' check (status in ('pending', 'reviewed', 'resolved')),
    created_at timestamptz not null default now(),
    constraint reports_no_self check (reporter_id <> reported_id)
);

create table if not exists public.payment_orders (
    id uuid primary key default gen_random_uuid(),
    order_id text not null unique,
    user_id uuid not null references public.profiles(id) on delete cascade,
    target_tier text not null check (target_tier in ('member_50', 'member_100', 'member', 'vip')),
    amount integer not null check (amount > 0),
    status text not null default 'pending' check (
        status in ('pending', 'settlement', 'capture', 'deny', 'cancel', 'expire', 'failure')
    ),
    payment_type text,
    snap_token text,
    snap_redirect_url text,
    raw_notification jsonb,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- -----------------------------------------------------------------------------
-- 2. INDEKS PERFORMA
-- -----------------------------------------------------------------------------

create index if not exists idx_profiles_explore
    on public.profiles (role, gender, is_active, last_active_at desc);

create index if not exists idx_profiles_city_age
    on public.profiles (city, age);

create index if not exists idx_likes_from_user on public.likes (from_user_id);
create index if not exists idx_likes_to_user on public.likes (to_user_id);

create index if not exists idx_messages_conversation
    on public.messages (sender_id, receiver_id, created_at asc);

create index if not exists idx_messages_receiver
    on public.messages (receiver_id, created_at desc);

create index if not exists idx_private_notes_owner
    on public.private_notes (owner_id, target_user_id);

create index if not exists idx_blocks_blocker on public.blocks (blocker_id);
create index if not exists idx_blocks_blocked on public.blocks (blocked_id);

create index if not exists idx_payment_orders_user
    on public.payment_orders (user_id, created_at desc);

-- -----------------------------------------------------------------------------
-- 3. FUNGSI PEMBANTU & RPC KEAMANAN SERVER (TERMASUK SUPER ADMIN)
-- -----------------------------------------------------------------------------

create or replace function public.is_super_admin()
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.profiles p
        where p.id = auth.uid()
          and p.role = 'super_admin'
    );
$$;

create or replace function public.is_blocked_between(user_a uuid, user_b uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1
        from public.blocks b
        where (b.blocker_id = user_a and b.blocked_id = user_b)
           or (b.blocker_id = user_b and b.blocked_id = user_a)
    );
$$;

create or replace function public.is_mutual_match(user_a uuid, user_b uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select exists (
        select 1 from public.likes l1
        where l1.from_user_id = user_a and l1.to_user_id = user_b
    )
    and exists (
        select 1 from public.likes l2
        where l2.from_user_id = user_b and l2.to_user_id = user_a
    )
    and not public.is_blocked_between(user_a, user_b);
$$;

create or replace function public.can_chat_with(p_sender uuid, p_receiver uuid)
returns boolean
language sql
stable
security definer
set search_path = public
as $$
    select (
        exists (
            select 1 from public.likes l
            where l.from_user_id = p_sender and l.to_user_id = p_receiver
        )
        or exists (
            select 1 from public.messages m
            where m.sender_id = p_receiver and m.receiver_id = p_sender
        )
    )
    and not public.is_blocked_between(p_sender, p_receiver);
$$;

-- RPC: mencatat pelanggaran pengiriman nomor telepon/WA (auto-delete).
-- Peringatan 1..3 dicatat; pengulangan ke-4 memblokir fitur obrolan sampai Admin membuka blokir.
create or replace function public.record_chat_contact_violation(
    p_reason text default ''
)
returns table (
    chat_warning_count integer,
    is_chat_blocked boolean
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_curr integer := 0;
    v_next integer := 0;
    v_blocked boolean := false;
    v_reason text := 'Fitur obrolan diblokir otomatis karena mengulangi pengiriman nomor telepon/WhatsApp setelah 3 kali peringatan.';
begin
    if v_uid is null then
        raise exception 'Sesi login tidak valid.';
    end if;

    select p.chat_warning_count, p.is_chat_blocked
    into v_curr, v_blocked
    from public.profiles p
    where p.id = v_uid
    for update;

    if v_blocked then
        return query select v_curr, true;
        return;
    end if;

    v_next := coalesce(v_curr, 0) + 1;
    if v_next > 3 then
        v_blocked := true;
        update public.profiles
        set
            chat_warning_count = v_next,
            is_chat_blocked = true,
            chat_blocked_reason = coalesce(nullif(trim(p_reason), ''), v_reason),
            updated_at = now()
        where id = v_uid;
    else
        update public.profiles
        set
            chat_warning_count = v_next,
            updated_at = now()
        where id = v_uid;
    end if;

    return query select v_next, v_blocked;
end;
$$;

create or replace function public.touch_last_active()
returns timestamptz
language plpgsql
security definer
set search_path = public
as $$
declare
    v_now timestamptz := now();
begin
    if auth.uid() is null then
        raise exception 'Sesi login tidak valid.';
    end if;

    update public.profiles
    set last_active_at = v_now
    where id = auth.uid();

    return v_now;
end;
$$;

-- Mengambil daftar ringkas akun yang diblokir oleh pengguna saat ini saja
-- agar dapat ditampilkan pada menu "Buka Blokir" tanpa membuka akses RLS profiles.
create or replace function public.get_my_blocked_users()
returns table (
    blocked_id uuid,
    name text,
    city text,
    gender text,
    blocked_at timestamptz
)
language sql
stable
security definer
set search_path = public
as $$
    select
        b.blocked_id,
        p.name,
        p.city,
        p.gender,
        b.created_at as blocked_at
    from public.blocks b
    join public.profiles p on p.id = b.blocked_id
    where b.blocker_id = auth.uid()
    order by b.created_at desc;
$$;

-- RPC khusus Super Admin: mengambil email peserta dari auth.users
create or replace function public.admin_get_participant_emails()
returns table (
    user_id uuid,
    email text
)
language plpgsql
stable
security definer
set search_path = public, auth
as $$
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat melihat email peserta.'
            using errcode = '42501';
    end if;

    return query
    select u.id as user_id, coalesce(u.email, '')::text as email
    from auth.users u
    join public.profiles p on p.id = u.id
    where p.role = 'user';
end;
$$;

-- RPC khusus Super Admin: memperbarui verifikasi, paket, status aktif, & buka blokir chat peserta
create or replace function public.admin_update_participant(
    p_user_id uuid,
    p_is_verified boolean,
    p_plan_tier text,
    p_is_active boolean,
    p_unblock_chat boolean default false
)
returns public.profiles
language plpgsql
security definer
set search_path = public
as $$
declare
    v_updated public.profiles;
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat mengelola akun peserta.'
            using errcode = '42501';
    end if;

    if p_plan_tier not in ('free', 'member_50', 'member_100', 'member', 'vip') then
        raise exception 'Paket keanggotaan tidak valid: %', p_plan_tier;
    end if;

    update public.profiles
    set
        is_verified = p_is_verified,
        plan_tier = p_plan_tier,
        is_active = p_is_active,
        is_chat_blocked = case when p_unblock_chat then false else is_chat_blocked end,
        chat_warning_count = case when p_unblock_chat then 0 else chat_warning_count end,
        chat_blocked_reason = case when p_unblock_chat then '' else chat_blocked_reason end,
        updated_at = now()
    where id = p_user_id
      and role = 'user'
    returning * into v_updated;

    if v_updated.id is null then
        raise exception 'Data peserta tidak ditemukan.';
    end if;

    return v_updated;
end;
$$;

-- RPC khusus Super Admin: memperbarui status laporan moderasi
create or replace function public.admin_resolve_report(
    p_report_id uuid,
    p_status text
)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if not public.is_super_admin() then
        raise exception 'Akses ditolak: hanya Super Admin yang dapat menindaklanjuti laporan.'
            using errcode = '42501';
    end if;

    if p_status not in ('pending', 'reviewed', 'resolved') then
        raise exception 'Status laporan tidak valid: %', p_status;
    end if;

    update public.reports
    set status = p_status
    where id = p_report_id;
end;
$$;

grant execute on function public.is_super_admin() to authenticated;
grant execute on function public.can_chat_with(uuid, uuid) to authenticated;
grant execute on function public.record_chat_contact_violation(text) to authenticated;
grant execute on function public.touch_last_active() to authenticated;
grant execute on function public.get_my_blocked_users() to authenticated;
grant execute on function public.admin_get_participant_emails() to authenticated;
grant execute on function public.admin_update_participant(uuid, boolean, text, boolean, boolean) to authenticated;
grant execute on function public.admin_resolve_report(uuid, text) to authenticated;

-- -----------------------------------------------------------------------------
-- 4. TRIGGER SERVER (PROTEKSI PRIVILEGE & PENEGAKAN KUOTA)
-- -----------------------------------------------------------------------------

create or replace function public.set_updated_at_timestamp()
returns trigger
language plpgsql
as $$
begin
    new.updated_at := now();
    return new;
end;
$$;

create or replace function public.protect_profile_privileged_fields()
returns trigger
language plpgsql
as $$
declare
    v_role text := coalesce(current_setting('role', true), '');
begin
    -- Hanya service_role / fungsi security definer server yang boleh mengubah role, plan_tier, is_verified, & moderasi chat
    if v_role <> 'service_role' and current_user not in ('postgres', 'supabase_admin') then
        if tg_op = 'INSERT' then
            new.role := 'user';
            new.plan_tier := 'free';
            new.is_verified := false;
            new.chat_warning_count := 0;
            new.is_chat_blocked := false;
            new.chat_blocked_reason := '';
        elsif tg_op = 'UPDATE' then
            if new.role is distinct from old.role then
                raise exception 'Perubahan peran akun hanya dapat dilakukan melalui administrator database.'
                    using errcode = '42501';
            end if;
            if new.plan_tier is distinct from old.plan_tier then
                raise exception 'Perubahan paket keanggotaan hanya dapat dilakukan melalui verifikasi pembayaran server.'
                    using errcode = '42501';
            end if;
            if new.is_verified is distinct from old.is_verified then
                raise exception 'Status terverifikasi hanya dapat diubah oleh tim verifikasi Sakinah.'
                    using errcode = '42501';
            end if;
            if new.chat_warning_count is distinct from old.chat_warning_count
                or new.is_chat_blocked is distinct from old.is_chat_blocked
                or new.chat_blocked_reason is distinct from old.chat_blocked_reason then
                raise exception 'Status moderasi obrolan hanya dapat diubah oleh sistem server atau Admin Sakinah.'
                    using errcode = '42501';
            end if;
        end if;
    end if;

    new.updated_at := now();
    return new;
end;
$$;

drop trigger if exists trg_profiles_protect_privileged on public.profiles;
create trigger trg_profiles_protect_privileged
    before insert or update on public.profiles
    for each row
    execute function public.protect_profile_privileged_fields();

create or replace function public.enforce_like_rules_and_quota()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_from_gender text;
    v_from_role text;
    v_to_gender text;
    v_to_active boolean;
    v_to_role text;
begin
    if new.from_user_id = new.to_user_id then
        raise exception 'Anda tidak dapat menyukai profil sendiri.';
    end if;

    if public.is_blocked_between(new.from_user_id, new.to_user_id) then
        raise exception 'Interaksi tidak diizinkan karena salah satu akun memblokir.'
            using errcode = '42501';
    end if;

    select gender, role into v_from_gender, v_from_role
    from public.profiles
    where id = new.from_user_id;

    select gender, is_active, role into v_to_gender, v_to_active, v_to_role
    from public.profiles
    where id = new.to_user_id;

    if v_from_gender is null or v_to_gender is null then
        raise exception 'Profil tidak ditemukan.';
    end if;

    if v_from_role <> 'user' or v_to_role <> 'user' then
        raise exception 'Akun Super Admin tidak ikut serta dalam daftar ta''aruf.';
    end if;

    if v_from_gender = v_to_gender then
        raise exception 'Pilihan ta''aruf hanya tersedia untuk lawan jenis.';
    end if;

    if not v_to_active then
        raise exception 'Profil calon sedang tidak aktif di daftar Jelajahi.';
    end if;

    -- Menyukai calon tanpa batas untuk seluruh paket (Gratis s/d VIP 500 Rb)
    return new;
end;
$$;

drop trigger if exists trg_likes_enforce_quota on public.likes;
create trigger trg_likes_enforce_quota
    before insert on public.likes
    for each row
    execute function public.enforce_like_rules_and_quota();

create or replace function public.enforce_message_rules_and_quota()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_sender_tier text;
    v_is_chat_blocked boolean;
    v_sent_count integer;
    v_distinct_partners integer;
    v_max_partners integer;
    v_max_messages integer;
begin
    if new.sender_id = new.receiver_id then
        raise exception 'Tidak dapat mengirim pesan ke diri sendiri.';
    end if;

    if public.is_blocked_between(new.sender_id, new.receiver_id) then
        raise exception 'USER_BLOCKED: Tidak dapat mengirim pesan karena akun saling memblokir.'
            using errcode = '42501';
    end if;

    if not public.can_chat_with(new.sender_id, new.receiver_id) then
        raise exception 'NOT_LIKED_FOR_CHAT: Sukai profil calon terlebih dahulu untuk memulai obrolan.'
            using errcode = '42501';
    end if;

    select plan_tier, is_chat_blocked
    into v_sender_tier, v_is_chat_blocked
    from public.profiles
    where id = new.sender_id;

    if coalesce(v_is_chat_blocked, false) then
        raise exception 'CHAT_BLOCKED_BY_MODERATION: Fitur obrolan Anda diblokir karena pelanggaran pengiriman nomor telepon/WA. Silakan hubungi Admin Sakinah untuk membuka blokiran.'
            using errcode = '42501';
    end if;

    v_max_partners := case v_sender_tier
        when 'free' then 3
        when 'member_50' then 10
        when 'member_100' then 20
        when 'member' then 30
        when 'vip' then null
        else 3
    end;

    v_max_messages := case v_sender_tier
        when 'free' then 3
        when 'member_50' then 10
        when 'member_100' then 20
        when 'member' then 30
        when 'vip' then null
        else 3
    end;

    select count(*) into v_sent_count
    from public.messages
    where sender_id = new.sender_id
      and receiver_id = new.receiver_id;

    if v_sent_count = 0 and v_max_partners is not null then
        select count(distinct receiver_id) into v_distinct_partners
        from public.messages
        where sender_id = new.sender_id;

        if v_distinct_partners >= v_max_partners then
            raise exception 'QUOTA_CHAT_PARTNERS_EXCEEDED: Batas berkomunikasi obrolan paket % (maksimal % orang pilihan) telah tercapai. Silakan upgrade paket.',
                v_sender_tier, v_max_partners
                using errcode = 'P0001';
        end if;
    end if;

    if v_max_messages is not null and v_sent_count >= v_max_messages then
        raise exception 'QUOTA_MESSAGES_EXCEEDED: Kuota pembicaraan obrolan paket % (maksimal % kali chat per pilihan) telah habis. Silakan upgrade paket.',
            v_sender_tier, v_max_messages
            using errcode = 'P0001';
    end if;

    return new;
end;
$$;

drop trigger if exists trg_messages_enforce_quota on public.messages;
create trigger trg_messages_enforce_quota
    before insert on public.messages
    for each row
    execute function public.enforce_message_rules_and_quota();

drop trigger if exists trg_private_notes_updated_at on public.private_notes;
create trigger trg_private_notes_updated_at
    before update on public.private_notes
    for each row
    execute function public.set_updated_at_timestamp();

drop trigger if exists trg_payment_orders_updated_at on public.payment_orders;
create trigger trg_payment_orders_updated_at
    before update on public.payment_orders
    for each row
    execute function public.set_updated_at_timestamp();

-- -----------------------------------------------------------------------------
-- 5. ROW-LEVEL SECURITY (RLS)
-- -----------------------------------------------------------------------------

alter table public.profiles enable row level security;
alter table public.likes enable row level security;
alter table public.messages enable row level security;
alter table public.private_notes enable row level security;
alter table public.blocks enable row level security;
alter table public.reports enable row level security;
alter table public.payment_orders enable row level security;

-- PROFILES (Super Admin dapat melihat seluruh data peserta; peserta biasa hanya melihat role='user' yang tidak diblokir)
drop policy if exists "profiles_select_visible" on public.profiles;
create policy "profiles_select_visible"
    on public.profiles for select
    to authenticated
    using (
        id = auth.uid()
        or public.is_super_admin()
        or (
            role = 'user'
            and not public.is_blocked_between(auth.uid(), id)
            and (
                is_active = true
                or public.is_mutual_match(auth.uid(), id)
                or exists (
                    select 1 from public.likes l
                    where l.from_user_id = auth.uid() and l.to_user_id = public.profiles.id
                )
                or exists (
                    select 1 from public.messages m
                    where (m.sender_id = auth.uid() and m.receiver_id = public.profiles.id)
                       or (m.sender_id = public.profiles.id and m.receiver_id = auth.uid())
                )
            )
        )
    );

drop policy if exists "profiles_insert_own" on public.profiles;
create policy "profiles_insert_own"
    on public.profiles for insert
    to authenticated
    with check (id = auth.uid());

drop policy if exists "profiles_update_own" on public.profiles;
create policy "profiles_update_own"
    on public.profiles for update
    to authenticated
    using (id = auth.uid())
    with check (id = auth.uid());

-- LIKES (Super Admin dapat melihat data kecocokan untuk statistik dashboard)
drop policy if exists "likes_select_own_unblocked" on public.likes;
create policy "likes_select_own_unblocked"
    on public.likes for select
    to authenticated
    using (
        public.is_super_admin()
        or (
            (from_user_id = auth.uid() or to_user_id = auth.uid())
            and not public.is_blocked_between(from_user_id, to_user_id)
        )
    );

drop policy if exists "likes_insert_own" on public.likes;
create policy "likes_insert_own"
    on public.likes for insert
    to authenticated
    with check (
        from_user_id = auth.uid()
        and not public.is_blocked_between(from_user_id, to_user_id)
    );

drop policy if exists "likes_delete_own" on public.likes;
create policy "likes_delete_own"
    on public.likes for delete
    to authenticated
    using (from_user_id = auth.uid());

-- MESSAGES
drop policy if exists "messages_select_own_unblocked" on public.messages;
create policy "messages_select_own_unblocked"
    on public.messages for select
    to authenticated
    using (
        (sender_id = auth.uid() or receiver_id = auth.uid())
        and not public.is_blocked_between(sender_id, receiver_id)
    );

drop policy if exists "messages_insert_mutual_unblocked" on public.messages;
drop policy if exists "messages_insert_allowed_unblocked" on public.messages;
create policy "messages_insert_allowed_unblocked"
    on public.messages for insert
    to authenticated
    with check (
        sender_id = auth.uid()
        and public.can_chat_with(sender_id, receiver_id)
        and not public.is_blocked_between(sender_id, receiver_id)
    );

-- PRIVATE NOTES (tetap rahasia: hanya bisa diakses pemiliknya sendiri)
drop policy if exists "private_notes_select_owner" on public.private_notes;
create policy "private_notes_select_owner"
    on public.private_notes for select
    to authenticated
    using (owner_id = auth.uid());

drop policy if exists "private_notes_insert_owner" on public.private_notes;
create policy "private_notes_insert_owner"
    on public.private_notes for insert
    to authenticated
    with check (owner_id = auth.uid());

drop policy if exists "private_notes_update_owner" on public.private_notes;
create policy "private_notes_update_owner"
    on public.private_notes for update
    to authenticated
    using (owner_id = auth.uid())
    with check (owner_id = auth.uid());

drop policy if exists "private_notes_delete_owner" on public.private_notes;
create policy "private_notes_delete_owner"
    on public.private_notes for delete
    to authenticated
    using (owner_id = auth.uid());

-- BLOCKS
drop policy if exists "blocks_select_own" on public.blocks;
create policy "blocks_select_own"
    on public.blocks for select
    to authenticated
    using (blocker_id = auth.uid() or public.is_super_admin());

drop policy if exists "blocks_insert_own" on public.blocks;
create policy "blocks_insert_own"
    on public.blocks for insert
    to authenticated
    with check (blocker_id = auth.uid());

drop policy if exists "blocks_delete_own" on public.blocks;
create policy "blocks_delete_own"
    on public.blocks for delete
    to authenticated
    using (blocker_id = auth.uid());

-- REPORTS (Super Admin dapat melihat & menindaklanjuti seluruh laporan)
drop policy if exists "reports_select_own" on public.reports;
create policy "reports_select_own"
    on public.reports for select
    to authenticated
    using (reporter_id = auth.uid() or public.is_super_admin());

drop policy if exists "reports_insert_own" on public.reports;
create policy "reports_insert_own"
    on public.reports for insert
    to authenticated
    with check (reporter_id = auth.uid());

drop policy if exists "reports_update_super_admin" on public.reports;
create policy "reports_update_super_admin"
    on public.reports for update
    to authenticated
    using (public.is_super_admin())
    with check (public.is_super_admin());

-- PAYMENT ORDERS (Super Admin dapat memantau seluruh transaksi; mutasi hanya dari Edge Function)
drop policy if exists "payment_orders_select_own" on public.payment_orders;
create policy "payment_orders_select_own"
    on public.payment_orders for select
    to authenticated
    using (user_id = auth.uid() or public.is_super_admin());

-- -----------------------------------------------------------------------------
-- 6. AKTIFKAN REALTIME UNTUK TABEL MESSAGES
-- -----------------------------------------------------------------------------

alter table public.messages replica identity full;

do $$
begin
    if not exists (
        select 1
        from pg_publication_tables
        where pubname = 'supabase_realtime'
          and schemaname = 'public'
          and tablename = 'messages'
    ) then
        alter publication supabase_realtime add table public.messages;
    end if;
end
$$;

-- -----------------------------------------------------------------------------
-- 6b. KONTAK WALI (KHUSUS AKHWAT, TERLINDUNGI RLS) & JADWAL NADZOR
-- -----------------------------------------------------------------------------

create table if not exists public.profile_wali_contacts (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    wali_name text not null default '',
    wali_whatsapp text not null default '',
    updated_at timestamptz not null default now()
);

create table if not exists public.nadzor_requests (
    id uuid primary key default gen_random_uuid(),
    ikhwan_id uuid not null references public.profiles(id) on delete cascade,
    akhwat_id uuid not null references public.profiles(id) on delete cascade,
    wali_requested boolean not null default false,
    nadzor_day text not null default '',
    nadzor_date integer not null default 0 check (nadzor_date >= 0 and nadzor_date <= 31),
    nadzor_month text not null default '',
    nadzor_year integer not null default 2026,
    nadzor_time text not null default '',
    notes text not null default '',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint nadzor_no_self check (ikhwan_id <> akhwat_id),
    constraint nadzor_unique_pair unique (ikhwan_id, akhwat_id)
);

alter table public.profile_wali_contacts enable row level security;
alter table public.nadzor_requests enable row level security;

drop policy if exists "wali_contacts_select_own_or_admin" on public.profile_wali_contacts;
create policy "wali_contacts_select_own_or_admin"
    on public.profile_wali_contacts for select
    to authenticated
    using (user_id = auth.uid() or public.is_super_admin());

drop policy if exists "wali_contacts_upsert_own" on public.profile_wali_contacts;
create policy "wali_contacts_upsert_own"
    on public.profile_wali_contacts for all
    to authenticated
    using (user_id = auth.uid())
    with check (user_id = auth.uid());

drop policy if exists "nadzor_select_participants_or_admin" on public.nadzor_requests;
create policy "nadzor_select_participants_or_admin"
    on public.nadzor_requests for select
    to authenticated
    using (
        ikhwan_id = auth.uid()
        or akhwat_id = auth.uid()
        or public.is_super_admin()
    );

create or replace function public.upsert_my_wali_contact(
    p_wali_name text,
    p_wali_whatsapp text
)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_gender text;
    v_clean_wa text := regexp_replace(coalesce(p_wali_whatsapp, ''), '[^0-9+]', '', 'g');
    v_clean_name text := left(trim(coalesce(p_wali_name, '')), 100);
begin
    if v_uid is null then
        raise exception 'Sesi login tidak valid.';
    end if;

    select gender into v_gender from public.profiles where id = v_uid;
    if v_gender <> 'akhwat' then
        return;
    end if;

    insert into public.profile_wali_contacts (user_id, wali_name, wali_whatsapp, updated_at)
    values (v_uid, v_clean_name, left(v_clean_wa, 24), now())
    on conflict (user_id) do update
        set wali_name = excluded.wali_name,
            wali_whatsapp = excluded.wali_whatsapp,
            updated_at = now();

    update public.profiles
    set has_wali_contact = (v_clean_wa <> ''),
        updated_at = now()
    where id = v_uid;
end;
$$;

create or replace function public.get_my_wali_contact()
returns table (
    wali_name text,
    wali_whatsapp text
)
language sql
stable
security definer
set search_path = public
as $$
    select coalesce(w.wali_name, ''), coalesce(w.wali_whatsapp, '')
    from public.profile_wali_contacts w
    where w.user_id = auth.uid();
$$;

create or replace function public.get_nadzor_info(p_partner_id uuid)
returns table (
    partner_id uuid,
    wali_requested boolean,
    has_wali_contact boolean,
    wali_name text,
    wali_whatsapp text,
    nadzor_day text,
    nadzor_date integer,
    nadzor_month text,
    nadzor_year integer,
    nadzor_time text,
    notes text,
    updated_at timestamptz
)
language plpgsql
stable
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_me_gender text;
    v_ikhwan_id uuid;
    v_akhwat_id uuid;
    v_req public.nadzor_requests;
    v_wname text := '';
    v_wwa text := '';
    v_can_reveal boolean := false;
begin
    if v_uid is null or not public.is_mutual_match(v_uid, p_partner_id) then
        return query select p_partner_id, false, false, '', '', '', 0, '', 2026, '', '', null::timestamptz;
        return;
    end if;

    select gender into v_me_gender from public.profiles where id = v_uid;
    if v_me_gender = 'ikhwan' then
        v_ikhwan_id := v_uid;
        v_akhwat_id := p_partner_id;
    else
        v_ikhwan_id := p_partner_id;
        v_akhwat_id := v_uid;
    end if;

    select * into v_req
    from public.nadzor_requests
    where ikhwan_id = v_ikhwan_id and akhwat_id = v_akhwat_id;

    select coalesce(w.wali_name, ''), coalesce(w.wali_whatsapp, '')
    into v_wname, v_wwa
    from public.profile_wali_contacts w
    where w.user_id = v_akhwat_id;

    v_can_reveal := coalesce(v_req.wali_requested, false) or (v_uid = v_akhwat_id);

    return query select
        p_partner_id,
        coalesce(v_req.wali_requested, false),
        (coalesce(v_wwa, '') <> ''),
        case when v_can_reveal then coalesce(v_wname, '') else '' end,
        case when v_can_reveal then coalesce(v_wwa, '') else '' end,
        coalesce(v_req.nadzor_day, ''),
        coalesce(v_req.nadzor_date, 0),
        coalesce(v_req.nadzor_month, ''),
        coalesce(v_req.nadzor_year, 2026),
        coalesce(v_req.nadzor_time, ''),
        coalesce(v_req.notes, ''),
        v_req.updated_at;
end;
$$;

create or replace function public.save_nadzor_and_reveal_wali(
    p_partner_id uuid,
    p_nadzor_day text default '',
    p_nadzor_date integer default 0,
    p_nadzor_month text default '',
    p_nadzor_year integer default 2026,
    p_nadzor_time text default '',
    p_notes text default ''
)
returns table (
    partner_id uuid,
    wali_requested boolean,
    has_wali_contact boolean,
    wali_name text,
    wali_whatsapp text,
    nadzor_day text,
    nadzor_date integer,
    nadzor_month text,
    nadzor_year integer,
    nadzor_time text,
    notes text,
    updated_at timestamptz
)
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_me_gender text;
    v_partner_gender text;
    v_existing public.nadzor_requests;
    v_day text;
    v_date integer;
    v_month text;
    v_year integer;
    v_time text;
    v_notes text;
begin
    if v_uid is null then
        raise exception 'Sesi login tidak valid.';
    end if;

    if not public.is_mutual_match(v_uid, p_partner_id) then
        raise exception 'Fitur hubungi wali & jadwal nadzor hanya terbuka untuk pasangan saling cocok.'
            using errcode = '42501';
    end if;

    select gender into v_me_gender from public.profiles where id = v_uid;
    select gender into v_partner_gender from public.profiles where id = p_partner_id;
    if v_me_gender <> 'ikhwan' or v_partner_gender <> 'akhwat' then
        raise exception 'Permintaan kontak wali & jadwal nadzor diajukan oleh pihak Ikhwan kepada wali Akhwat.'
            using errcode = '42501';
    end if;

    select * into v_existing
    from public.nadzor_requests
    where ikhwan_id = v_uid and akhwat_id = p_partner_id;

    v_day := coalesce(nullif(trim(p_nadzor_day), ''), v_existing.nadzor_day, '');
    v_date := case when coalesce(p_nadzor_date, 0) between 1 and 31 then p_nadzor_date else coalesce(v_existing.nadzor_date, 0) end;
    v_month := coalesce(nullif(trim(p_nadzor_month), ''), v_existing.nadzor_month, '');
    v_year := case when coalesce(p_nadzor_date, 0) between 1 and 31 then coalesce(p_nadzor_year, 2026) else coalesce(v_existing.nadzor_year, coalesce(p_nadzor_year, 2026)) end;
    v_time := coalesce(nullif(trim(p_nadzor_time), ''), v_existing.nadzor_time, '');
    v_notes := coalesce(nullif(trim(p_notes), ''), v_existing.notes, '');

    insert into public.nadzor_requests (
        ikhwan_id, akhwat_id, wali_requested,
        nadzor_day, nadzor_date, nadzor_month, nadzor_year, nadzor_time, notes,
        created_at, updated_at
    ) values (
        v_uid, p_partner_id, true,
        v_day, v_date, v_month, v_year, v_time, v_notes,
        now(), now()
    )
    on conflict (ikhwan_id, akhwat_id) do update
        set wali_requested = true,
            nadzor_day = excluded.nadzor_day,
            nadzor_date = excluded.nadzor_date,
            nadzor_month = excluded.nadzor_month,
            nadzor_year = excluded.nadzor_year,
            nadzor_time = excluded.nadzor_time,
            notes = excluded.notes,
            updated_at = now();

    return query select * from public.get_nadzor_info(p_partner_id);
end;
$$;

grant execute on function public.upsert_my_wali_contact(text, text) to authenticated;
grant execute on function public.get_my_wali_contact() to authenticated;
grant execute on function public.get_nadzor_info(uuid) to authenticated;
grant execute on function public.save_nadzor_and_reveal_wali(uuid, text, integer, text, integer, text, text) to authenticated;

-- -----------------------------------------------------------------------------
-- 7. CARA MENJADIKAN AKUN SEBAGAI SUPER ADMIN (JALANKAN DI SQL EDITOR)
-- -----------------------------------------------------------------------------
-- 1) Daftarkan akun terlebih dahulu dari aplikasi Sakinah (mis. admin@sakinah.id).
-- 2) Jalankan perintah SQL di bawah ini pada Supabase SQL Editor:
--
-- update public.profiles
-- set role = 'super_admin', is_verified = true, is_active = false
-- where id = (select id from auth.users where email = 'admin@sakinah.id');
