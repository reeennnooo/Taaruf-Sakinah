-- ============================================================================
-- Migrasi Supabase: Notifikasi Aktivitas Peserta & Izin Foto + Nama Asli
-- ============================================================================

create table if not exists public.activity_notifications (
    id uuid primary key default gen_random_uuid(),
    recipient_id uuid not null references public.profiles(id) on delete cascade,
    actor_id uuid null references public.profiles(id) on delete set null,
    event_type text not null,
    title text not null,
    body text not null,
    is_read boolean not null default false,
    created_at timestamptz not null default now()
);

create index if not exists idx_activity_notifications_recipient
    on public.activity_notifications(recipient_id, is_read, created_at desc);

alter table public.activity_notifications enable row level security;

drop policy if exists "activity_notifications_select_own" on public.activity_notifications;
create policy "activity_notifications_select_own"
    on public.activity_notifications for select
    to authenticated
    using (recipient_id = auth.uid());

drop policy if exists "activity_notifications_update_own" on public.activity_notifications;
create policy "activity_notifications_update_own"
    on public.activity_notifications for update
    to authenticated
    using (recipient_id = auth.uid())
    with check (recipient_id = auth.uid());

-- Helper nama inisial "Sakinah A.F."
create or replace function public.format_sakinah_initial_name(p_name text)
returns text
language plpgsql
immutable
as $$
declare
    v_trimmed text := trim(coalesce(p_name, ''));
    v_parts text[];
    v_part text;
    v_initials text := '';
    v_count integer := 0;
begin
    if v_trimmed = '' then
        return 'Sakinah';
    end if;
    if v_trimmed ~ '^Sakinah\s+([A-Z]\.)+$' then
        return v_trimmed;
    end if;
    v_parts := regexp_split_to_array(v_trimmed, '\s+');
    foreach v_part in array v_parts loop
        if v_part <> '' and v_part ~ '[A-Za-z]' then
            v_initials := v_initials || upper(substring(v_part from '[A-Za-z]')) || '.';
            v_count := v_count + 1;
            exit when v_count >= 4;
        end if;
    end loop;
    if v_initials = '' then
        return 'Sakinah';
    end if;
    return 'Sakinah ' || v_initials;
end;
$$;

-- Helper sisip notifikasi dengan opsi dedupe (menit)
create or replace function public.create_activity_notification(
    p_recipient_id uuid,
    p_actor_id uuid,
    p_event_type text,
    p_title text,
    p_body text,
    p_dedupe_minutes integer default 0
)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if p_recipient_id is null or (p_actor_id is not null and p_recipient_id = p_actor_id) then
        return;
    end if;
    if p_dedupe_minutes > 0 and p_actor_id is not null then
        if exists (
            select 1 from public.activity_notifications
            where recipient_id = p_recipient_id
              and actor_id = p_actor_id
              and event_type = p_event_type
              and created_at >= now() - make_interval(mins => p_dedupe_minutes)
        ) then
            return;
        end if;
    end if;
    insert into public.activity_notifications (recipient_id, actor_id, event_type, title, body)
    values (p_recipient_id, p_actor_id, p_event_type, left(p_title, 160), left(p_body, 1000));
end;
$$;

-- Izinkan permintaan foto & nama asli meski pemilik belum mengunggah foto + kirim notifikasi
create or replace function public.request_photo_access(p_owner_id uuid)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_me_gender text;
    v_owner_gender text;
    v_owner_role text;
    v_existing record;
    v_new_id uuid;
begin
    if v_uid is null or p_owner_id is null or v_uid = p_owner_id then
        raise exception 'Calon pasangan tidak valid.';
    end if;
    select gender into v_me_gender from public.profiles where id = v_uid;
    select gender, role into v_owner_gender, v_owner_role from public.profiles where id = p_owner_id;
    if v_me_gender is null or v_owner_gender is null or v_owner_role = 'super_admin' or v_me_gender = v_owner_gender then
        raise exception 'Permintaan izin hanya dapat diajukan kepada calon lawan jenis.';
    end if;
    if public.is_blocked_between(v_uid, p_owner_id) then
        raise exception 'Permintaan tidak dapat diproses.';
    end if;

    select id, status into v_existing
    from public.photo_access_requests
    where requester_id = v_uid and owner_id = p_owner_id;

    if found then
        if v_existing.status = 'declined' then
            update public.photo_access_requests
            set status = 'pending', updated_at = now()
            where id = v_existing.id;
            perform public.create_activity_notification(
                p_owner_id, v_uid, 'photo_request',
                'Permohonan Izin Foto & Nama',
                '{{ACTOR}} kembali memohon izin untuk melihat foto dan nama asli Anda.'
            );
            return jsonb_build_object('id', v_existing.id, 'status', 'pending');
        end if;
        return jsonb_build_object('id', v_existing.id, 'status', v_existing.status);
    end if;

    insert into public.photo_access_requests (requester_id, owner_id, status)
    values (v_uid, p_owner_id, 'pending')
    returning id into v_new_id;

    perform public.create_activity_notification(
        p_owner_id, v_uid, 'photo_request',
        'Permohonan Izin Foto & Nama',
        '{{ACTOR}} memohon izin untuk melihat foto dan nama asli Anda.'
    );
    return jsonb_build_object('id', v_new_id, 'status', 'pending');
end;
$$;

create or replace function public.respond_photo_request(p_request_id uuid, p_approve boolean)
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_req record;
    v_status text := case when p_approve then 'approved' else 'declined' end;
begin
    select id, owner_id, requester_id into v_req
    from public.photo_access_requests
    where id = p_request_id;
    if not found or v_req.owner_id <> v_uid then
        raise exception 'Permintaan tidak ditemukan.';
    end if;
    update public.photo_access_requests
    set status = v_status, updated_at = now()
    where id = p_request_id;

    perform public.create_activity_notification(
        v_req.requester_id, v_uid,
        case when p_approve then 'photo_approved' else 'photo_declined' end,
        case when p_approve then 'Izin Foto & Nama Disetujui' else 'Permohonan Foto & Nama Belum Disetujui' end,
        case when p_approve
            then '{{ACTOR}} mengizinkan Anda melihat foto dan nama aslinya.'
            else '{{ACTOR}} belum berkenan membuka foto dan nama aslinya saat ini.'
        end
    );
    return jsonb_build_object('id', p_request_id, 'status', v_status);
end;
$$;

-- Trigger notifikasi otomatis: Like / Saling Cocok
create or replace function public.notify_on_like_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_mutual boolean;
begin
    select exists(
        select 1 from public.likes
        where from_user_id = new.to_user_id and to_user_id = new.from_user_id
    ) into v_mutual;

    if v_mutual then
        perform public.create_activity_notification(
            new.to_user_id, new.from_user_id, 'mutual_match',
            'Saling Cocok Ta''aruf!',
            'Alhamdulillah, Anda dan {{ACTOR}} kini saling cocok! Ruang obrolan & Nadzor telah terbuka.'
        );
    else
        perform public.create_activity_notification(
            new.to_user_id, new.from_user_id, 'like',
            'Ada yang Menyukai Profil Anda',
            '{{ACTOR}} menyukai profil ta''aruf Anda. Buka Sakinah untuk melihat biodatanya.'
        );
    end if;
    return new;
end;
$$;

drop trigger if exists trg_notify_on_like_insert on public.likes;
create trigger trg_notify_on_like_insert
    after insert on public.likes
    for each row execute function public.notify_on_like_insert();

-- Trigger notifikasi otomatis: Pesan Obrolan Baru
create or replace function public.notify_on_message_insert()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
begin
    perform public.create_activity_notification(
        new.receiver_id, new.sender_id, 'chat_message',
        'Pesan Baru dari {{ACTOR}}',
        case when char_length(new.content) > 90 then left(new.content, 87) || '...' else new.content end
    );
    return new;
end;
$$;

drop trigger if exists trg_notify_on_message_insert on public.messages;
create trigger trg_notify_on_message_insert
    after insert on public.messages
    for each row execute function public.notify_on_message_insert();

-- Trigger notifikasi otomatis: Pengajuan Nadzor / Kontak Wali
create or replace function public.notify_on_nadzor_change()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_has_sched boolean := coalesce(new.nadzor_day, '') <> '' and coalesce(new.nadzor_date, 0) > 0
        and coalesce(new.nadzor_month, '') <> '' and coalesce(new.nadzor_time, '') <> '';
begin
    perform public.create_activity_notification(
        new.akhwat_id, new.ikhwan_id, 'nadzor_update',
        case when v_has_sched then 'Jadwal Nadzor Diajukan' else 'Permintaan Kontak Wali' end,
        case when v_has_sched
            then format('{{ACTOR}} mengajukan jadwal Nadzor (%s, %s %s %s • %s) dan meminta kontak Wali.',
                new.nadzor_day, new.nadzor_date, new.nadzor_month, new.nadzor_year, new.nadzor_time)
            else '{{ACTOR}} menekan Hubungi Wali untuk melanjutkan proses ta''aruf.'
        end
    );
    return new;
end;
$$;

drop trigger if exists trg_notify_on_nadzor_change on public.nadzor_requests;
create trigger trg_notify_on_nadzor_change
    after insert or update on public.nadzor_requests
    for each row execute function public.notify_on_nadzor_change();

-- RPC: Catat kunjungan biodata (dedupe 30 menit)
create or replace function public.record_biodata_view(p_target_user_id uuid)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_me_gender text;
    v_me_role text;
    v_target_gender text;
    v_target_role text;
begin
    if v_uid is null or p_target_user_id is null or v_uid = p_target_user_id then
        return;
    end if;
    select gender, role into v_me_gender, v_me_role from public.profiles where id = v_uid;
    select gender, role into v_target_gender, v_target_role from public.profiles where id = p_target_user_id;
    if v_me_role = 'user' and v_target_role = 'user'
        and v_me_gender <> v_target_gender
        and not public.is_blocked_between(v_uid, p_target_user_id)
    then
        perform public.create_activity_notification(
            p_target_user_id, v_uid, 'biodata_view',
            'Biodata Anda Dilihat',
            '{{ACTOR}} baru saja melihat biodata ta''aruf Anda.',
            30
        );
    end if;
end;
$$;

grant execute on function public.record_biodata_view(uuid) to authenticated;

-- RPC: Ambil notifikasi aktivitas saya dengan nama aktor sesuai privasi
create or replace function public.get_my_notifications()
returns table (
    id uuid,
    event_type text,
    actor_id uuid,
    actor_name text,
    actor_gender text,
    title text,
    body text,
    is_read boolean,
    created_at timestamptz
)
language sql
security definer
set search_path = public
as $$
    with resolved as (
        select
            n.id,
            n.event_type,
            n.actor_id,
            coalesce(p.gender, '') as actor_gender,
            case
                when p.name is null then 'Peserta Sakinah'
                when exists(
                    select 1 from public.photo_access_requests r
                    where r.requester_id = auth.uid() and r.owner_id = n.actor_id and r.status = 'approved'
                ) then p.name
                else public.format_sakinah_initial_name(p.name)
            end as resolved_actor,
            n.title,
            n.body,
            n.is_read,
            n.created_at
        from public.activity_notifications n
        left join public.profiles p on p.id = n.actor_id
        where n.recipient_id = auth.uid()
        order by n.created_at desc
        limit 60
    )
    select
        id,
        event_type,
        actor_id,
        resolved_actor as actor_name,
        actor_gender,
        replace(title, '{{ACTOR}}', resolved_actor) as title,
        replace(body, '{{ACTOR}}', resolved_actor) as body,
        is_read,
        created_at
    from resolved;
$$;

grant execute on function public.get_my_notifications() to authenticated;

-- RPC: Tandai notifikasi dibaca
create or replace function public.mark_notifications_read(p_notification_id uuid default null)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
    if p_notification_id is not null then
        update public.activity_notifications
        set is_read = true
        where id = p_notification_id and recipient_id = auth.uid();
    else
        update public.activity_notifications
        set is_read = true
        where recipient_id = auth.uid() and is_read = false;
    end if;
end;
$$;

grant execute on function public.mark_notifications_read(uuid) to authenticated;
