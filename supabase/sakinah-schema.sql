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
    age integer not null check (age >= 15 and age <= 60),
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
    plan_tier text not null default 'free' check (plan_tier in ('free', 'member', 'vip')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

-- Pastikan kolom role tersedia bila tabel sudah dibuat sebelumnya
alter table public.profiles
    add column if not exists role text not null default 'user'
    check (role in ('user', 'super_admin'));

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
    target_tier text not null check (target_tier in ('member', 'vip')),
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

-- RPC khusus Super Admin: memperbarui verifikasi, paket, dan status aktif peserta
create or replace function public.admin_update_participant(
    p_user_id uuid,
    p_is_verified boolean,
    p_plan_tier text,
    p_is_active boolean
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

    if p_plan_tier not in ('free', 'member', 'vip') then
        raise exception 'Paket keanggotaan tidak valid: %', p_plan_tier;
    end if;

    update public.profiles
    set
        is_verified = p_is_verified,
        plan_tier = p_plan_tier,
        is_active = p_is_active,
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
grant execute on function public.touch_last_active() to authenticated;
grant execute on function public.get_my_blocked_users() to authenticated;
grant execute on function public.admin_get_participant_emails() to authenticated;
grant execute on function public.admin_update_participant(uuid, boolean, text, boolean) to authenticated;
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
    -- Hanya service_role / fungsi security definer server yang boleh mengubah role, plan_tier, & is_verified
    if v_role <> 'service_role' and current_user not in ('postgres', 'supabase_admin') then
        if tg_op = 'INSERT' then
            new.role := 'user';
            new.plan_tier := 'free';
            new.is_verified := false;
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
    v_from_tier text;
    v_from_role text;
    v_to_gender text;
    v_to_active boolean;
    v_to_role text;
    v_like_count integer;
    v_max_likes integer;
begin
    if new.from_user_id = new.to_user_id then
        raise exception 'Anda tidak dapat menyukai profil sendiri.';
    end if;

    if public.is_blocked_between(new.from_user_id, new.to_user_id) then
        raise exception 'Interaksi tidak diizinkan karena salah satu akun memblokir.'
            using errcode = '42501';
    end if;

    select gender, plan_tier, role into v_from_gender, v_from_tier, v_from_role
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

    v_max_likes := case v_from_tier
        when 'free' then 2
        when 'member' then 5
        when 'vip' then null
        else 2
    end;

    if v_max_likes is not null then
        select count(*) into v_like_count
        from public.likes
        where from_user_id = new.from_user_id;

        if v_like_count >= v_max_likes then
            raise exception 'QUOTA_LIKES_EXCEEDED: Kuota pilihan calon untuk paket % (maksimal % calon) telah habis. Silakan upgrade paket.',
                v_from_tier, v_max_likes
                using errcode = 'P0001';
        end if;
    end if;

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
    v_sent_count integer;
    v_max_messages integer;
begin
    if new.sender_id = new.receiver_id then
        raise exception 'Tidak dapat mengirim pesan ke diri sendiri.';
    end if;

    if public.is_blocked_between(new.sender_id, new.receiver_id) then
        raise exception 'USER_BLOCKED: Tidak dapat mengirim pesan karena akun saling memblokir.'
            using errcode = '42501';
    end if;

    if not public.is_mutual_match(new.sender_id, new.receiver_id) then
        raise exception 'NOT_MUTUAL_MATCH: Ruang obrolan hanya terbuka jika kedua belah pihak saling cocok.'
            using errcode = '42501';
    end if;

    select plan_tier into v_sender_tier
    from public.profiles
    where id = new.sender_id;

    v_max_messages := case v_sender_tier
        when 'free' then 2
        when 'member' then 10
        when 'vip' then null
        else 2
    end;

    if v_max_messages is not null then
        select count(*) into v_sent_count
        from public.messages
        where sender_id = new.sender_id
          and receiver_id = new.receiver_id;

        if v_sent_count >= v_max_messages then
            raise exception 'QUOTA_MESSAGES_EXCEEDED: Kuota pesan untuk paket % (maksimal % pesan per calon) telah habis. Silakan upgrade paket.',
                v_sender_tier, v_max_messages
                using errcode = 'P0001';
        end if;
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
create policy "messages_insert_mutual_unblocked"
    on public.messages for insert
    to authenticated
    with check (
        sender_id = auth.uid()
        and public.is_mutual_match(sender_id, receiver_id)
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
-- 7. CARA MENJADIKAN AKUN SEBAGAI SUPER ADMIN (JALANKAN DI SQL EDITOR)
-- -----------------------------------------------------------------------------
-- 1) Daftarkan akun terlebih dahulu dari aplikasi Sakinah (mis. admin@sakinah.id).
-- 2) Jalankan perintah SQL di bawah ini pada Supabase SQL Editor:
--
-- update public.profiles
-- set role = 'super_admin', is_verified = true, is_active = false
-- where id = (select id from auth.users where email = 'admin@sakinah.id');
