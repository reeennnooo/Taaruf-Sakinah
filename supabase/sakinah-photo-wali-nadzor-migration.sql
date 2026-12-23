-- =============================================================================
-- SAKINAH — Migrasi Foto Profil, Kontak WA Wali & Jadwal Nadzor (Supabase)
-- Jalankan skrip ini melalui Supabase SQL Editor (aman dijalankan ulang).
-- =============================================================================

alter table public.profiles
    add column if not exists photo_url text not null default '';

alter table public.profiles
    add column if not exists has_wali_contact boolean not null default false;

-- Tabel kontak wali khusus perempuan — dilindungi RLS agar hanya pemilik & Super Admin
-- yang dapat membaca langsung. Pihak Ikhwan hanya dapat melihatnya melalui RPC nadzor
-- setelah Saling Cocok dan mengajukan permintaan hubungi wali / jadwal nadzor.
create table if not exists public.profile_wali_contacts (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    wali_name text not null default '',
    wali_whatsapp text not null default '',
    updated_at timestamptz not null default now()
);

-- Tabel permintaan hubungi wali & jadwal nadzor antar pasangan saling cocok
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

-- RPC: Akhwat menyimpan/memperbarui nama & nomor WA wali secara aman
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

-- RPC: Membaca kontak wali milik sendiri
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

-- RPC: Membaca status nadzor & nomor WA wali (nomor WA wali hanya tampil bila sudah diminta Ikhwan yang saling cocok)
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

-- RPC: Ikhwan yang saling cocok meminta nomor WA wali & menentukan jadwal nadzor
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
