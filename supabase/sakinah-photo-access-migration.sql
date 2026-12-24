-- =============================================================================
-- SAKINAH — Migrasi Izin Melihat Foto (Supabase)
-- Jalankan skrip ini melalui Supabase SQL Editor (aman dijalankan ulang).
--
-- Foto profil dipindah ke tabel khusus `profile_photos` yang dilindungi RLS.
-- Foto hanya dapat dibaca oleh: pemilik, Super Admin, atau peminta yang sudah
-- disetujui pemilik foto (photo_access_requests.status = 'approved').
-- Kolom profiles.photo_url dikosongkan agar tidak bocor lewat query publik.
-- =============================================================================

alter table public.profiles
    add column if not exists has_photo boolean not null default false;

create table if not exists public.profile_photos (
    user_id uuid primary key references public.profiles(id) on delete cascade,
    photo_url text not null default '',
    updated_at timestamptz not null default now()
);

create table if not exists public.photo_access_requests (
    id uuid primary key default gen_random_uuid(),
    requester_id uuid not null references public.profiles(id) on delete cascade,
    owner_id uuid not null references public.profiles(id) on delete cascade,
    status text not null default 'pending' check (status in ('pending', 'approved', 'declined')),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    constraint photo_access_no_self check (requester_id <> owner_id),
    constraint photo_access_unique_pair unique (requester_id, owner_id)
);

create index if not exists idx_photo_access_owner on public.photo_access_requests(owner_id, status);

-- Pindahkan foto lama (jika ada) dari profiles ke profile_photos, lalu kosongkan kolom lama.
insert into public.profile_photos (user_id, photo_url)
select id, photo_url from public.profiles where coalesce(photo_url, '') <> ''
on conflict (user_id) do nothing;

update public.profiles set has_photo = true where coalesce(photo_url, '') <> '';
update public.profiles set photo_url = '' where coalesce(photo_url, '') <> '';

-- Pengaman: foto tidak boleh tersimpan di kolom publik profiles.photo_url.
create or replace function public.profiles_clear_public_photo()
returns trigger
language plpgsql
as $$
begin
    new.photo_url := '';
    return new;
end;
$$;

drop trigger if exists trg_profiles_clear_public_photo on public.profiles;
create trigger trg_profiles_clear_public_photo
    before insert or update on public.profiles
    for each row execute function public.profiles_clear_public_photo();

alter table public.profile_photos enable row level security;
alter table public.photo_access_requests enable row level security;

drop policy if exists "profile_photos_select_allowed" on public.profile_photos;
create policy "profile_photos_select_allowed"
    on public.profile_photos for select
    to authenticated
    using (
        user_id = auth.uid()
        or public.is_super_admin()
        or exists (
            select 1 from public.photo_access_requests r
            where r.owner_id = profile_photos.user_id
              and r.requester_id = auth.uid()
              and r.status = 'approved'
        )
    );

-- Penulisan foto hanya lewat RPC (security definer), bukan langsung dari aplikasi.
drop policy if exists "photo_requests_select_involved" on public.photo_access_requests;
create policy "photo_requests_select_involved"
    on public.photo_access_requests for select
    to authenticated
    using (requester_id = auth.uid() or owner_id = auth.uid() or public.is_super_admin());

-- Simpan / hapus foto milik sendiri.
create or replace function public.set_my_photo(p_photo_url text)
returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_photo text := coalesce(trim(p_photo_url), '');
begin
    if v_uid is null then
        raise exception 'Sesi masuk tidak ditemukan.';
    end if;
    if v_photo <> '' and v_photo !~ '^(data:image/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=]+|https?://\S+)$' then
        raise exception 'Format foto profil tidak didukung.';
    end if;

    if v_photo = '' then
        delete from public.profile_photos where user_id = v_uid;
        update public.profiles set has_photo = false where id = v_uid;
    else
        insert into public.profile_photos (user_id, photo_url, updated_at)
        values (v_uid, v_photo, now())
        on conflict (user_id) do update set photo_url = excluded.photo_url, updated_at = now();
        update public.profiles set has_photo = true where id = v_uid;
    end if;
end;
$$;

-- Ajukan permintaan melihat foto kepada calon lawan jenis.
create or replace function public.request_photo_access(p_owner_id uuid)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_me public.profiles%rowtype;
    v_owner public.profiles%rowtype;
    v_status text;
begin
    if v_uid is null then
        raise exception 'Sesi masuk tidak ditemukan.';
    end if;
    if p_owner_id is null or p_owner_id = v_uid then
        raise exception 'Calon pasangan tidak valid.';
    end if;

    select * into v_me from public.profiles where id = v_uid;
    select * into v_owner from public.profiles where id = p_owner_id;
    if v_me.id is null or v_owner.id is null
       or v_owner.role = 'super_admin'
       or v_me.gender = v_owner.gender then
        raise exception 'Permintaan foto hanya dapat diajukan kepada calon lawan jenis.';
    end if;
    if exists (
        select 1 from public.blocks b
        where (b.blocker_id = v_uid and b.blocked_id = p_owner_id)
           or (b.blocker_id = p_owner_id and b.blocked_id = v_uid)
    ) then
        raise exception 'Permintaan tidak dapat diproses.';
    end if;
    if not v_owner.has_photo then
        raise exception 'Calon pasangan belum mengunggah foto.';
    end if;

    select status into v_status from public.photo_access_requests
    where requester_id = v_uid and owner_id = p_owner_id;

    if v_status is null then
        insert into public.photo_access_requests (requester_id, owner_id, status)
        values (v_uid, p_owner_id, 'pending');
        return 'pending';
    elsif v_status = 'declined' then
        update public.photo_access_requests
        set status = 'pending', updated_at = now()
        where requester_id = v_uid and owner_id = p_owner_id;
        return 'pending';
    end if;
    return v_status;
end;
$$;

-- Pemilik foto menyetujui / menolak permintaan.
create or replace function public.respond_photo_request(p_request_id uuid, p_approve boolean)
returns text
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_new text := case when p_approve then 'approved' else 'declined' end;
begin
    if v_uid is null then
        raise exception 'Sesi masuk tidak ditemukan.';
    end if;
    update public.photo_access_requests
    set status = v_new, updated_at = now()
    where id = p_request_id and owner_id = v_uid;
    if not found then
        raise exception 'Permintaan foto tidak ditemukan.';
    end if;
    return v_new;
end;
$$;

-- Daftar permintaan masuk & keluar beserta data ringkas lawan bicara.
create or replace function public.get_photo_requests()
returns table (
    id uuid,
    direction text,
    peer_id uuid,
    peer_name text,
    peer_gender text,
    peer_age integer,
    peer_city text,
    hide_full_name boolean,
    is_mutual boolean,
    status text,
    created_at timestamptz,
    updated_at timestamptz
)
language sql
security definer
set search_path = public
stable
as $$
    select
        r.id,
        case when r.owner_id = auth.uid() then 'incoming' else 'outgoing' end as direction,
        p.id as peer_id,
        p.name as peer_name,
        p.gender as peer_gender,
        p.age as peer_age,
        p.city as peer_city,
        p.hide_full_name_until_match as hide_full_name,
        (
            exists (select 1 from public.likes a where a.from_user_id = p.id and a.to_user_id = auth.uid())
            and exists (select 1 from public.likes b where b.from_user_id = auth.uid() and b.to_user_id = p.id)
        ) as is_mutual,
        r.status,
        r.created_at,
        r.updated_at
    from public.photo_access_requests r
    join public.profiles p
      on p.id = case when r.owner_id = auth.uid() then r.requester_id else r.owner_id end
    where (r.owner_id = auth.uid() or r.requester_id = auth.uid())
      and not exists (
          select 1 from public.blocks bl
          where (bl.blocker_id = auth.uid() and bl.blocked_id = p.id)
             or (bl.blocker_id = p.id and bl.blocked_id = auth.uid())
      )
    order by (r.status = 'pending') desc, r.updated_at desc
    limit 200;
$$;

grant execute on function public.set_my_photo(text) to authenticated;
grant execute on function public.request_photo_access(uuid) to authenticated;
grant execute on function public.respond_photo_request(uuid, boolean) to authenticated;
grant execute on function public.get_photo_requests() to authenticated;
