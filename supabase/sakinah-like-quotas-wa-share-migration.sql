-- ============================================================================
-- Migrasi Supabase: Kuota Menyukai per Paket, Hapus Batal Suka & Bonus Share WA
-- ============================================================================
-- Kuota menyukai calon pasangan:
--   - Paket Gratis (Rp 0)      : 2 orang (+ bonus share WA)
--   - Member 50 Rb             : 5 orang (+ bonus share WA)
--   - Member 100 Rb            : 10 orang (+ bonus share WA)
--   - Member 200 Rb (member)   : 20 orang (+ bonus share WA)
--   - Member VIP 500 Rb (vip)  : Tanpa batas
-- Setiap pengiriman iklan unduh ke 5 grup WhatsApp memberi +2 kesempatan suka.
-- ============================================================================

alter table public.profiles
    add column if not exists bonus_like_quota integer not null default 0,
    add column if not exists wa_share_progress integer not null default 0;

-- 1. Lindungi kolom bonus_like_quota & wa_share_progress agar tidak bisa dimodifikasi klien langsung
create or replace function public.protect_profile_privileged_fields()
returns trigger
language plpgsql
as $$
declare
    v_role text := coalesce(current_setting('role', true), '');
begin
    if v_role <> 'service_role' and current_user not in ('postgres', 'supabase_admin') then
        if tg_op = 'INSERT' then
            new.role := 'user';
            new.plan_tier := 'free';
            new.is_verified := false;
            new.chat_warning_count := 0;
            new.is_chat_blocked := false;
            new.chat_blocked_reason := '';
            new.bonus_like_quota := 0;
            new.wa_share_progress := 0;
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
            if new.bonus_like_quota is distinct from old.bonus_like_quota
                or new.wa_share_progress is distinct from old.wa_share_progress then
                raise exception 'Bonus kuota suka hanya dapat diperbarui melalui sistem server.'
                    using errcode = '42501';
            end if;
        end if;
    end if;

    new.updated_at := now();
    return new;
end;
$$;

-- 2. Tegakkan kuota menyukai calon pasangan per paket + bonus share WhatsApp
create or replace function public.enforce_like_rules_and_quota()
returns trigger
language plpgsql
security definer
set search_path = public
as $$
declare
    v_from_gender text;
    v_from_role text;
    v_plan_tier text;
    v_bonus_likes integer;
    v_to_gender text;
    v_to_active boolean;
    v_to_role text;
    v_base_limit integer;
    v_max_allowed integer;
    v_current_count integer;
begin
    if new.from_user_id = new.to_user_id then
        raise exception 'Anda tidak dapat menyukai profil sendiri.';
    end if;

    if public.is_blocked_between(new.from_user_id, new.to_user_id) then
        raise exception 'Interaksi tidak diizinkan karena salah satu akun memblokir.'
            using errcode = '42501';
    end if;

    select gender, role, plan_tier, coalesce(bonus_like_quota, 0)
    into v_from_gender, v_from_role, v_plan_tier, v_bonus_likes
    from public.profiles
    where id = new.from_user_id
    for update;

    select gender, is_active, role
    into v_to_gender, v_to_active, v_to_role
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

    v_base_limit := case lower(coalesce(v_plan_tier, 'free'))
        when 'vip' then null
        when 'member_500' then null
        when 'member' then 20
        when 'member_200' then 20
        when 'member_100' then 10
        when 'member_50' then 5
        else 2
    end;

    if v_base_limit is not null then
        v_max_allowed := v_base_limit + greatest(v_bonus_likes, 0);
        select count(*) into v_current_count
        from public.likes
        where from_user_id = new.from_user_id;

        if v_current_count >= v_max_allowed then
            raise exception 'QUOTA_LIKES_EXCEEDED: Kuota menyukai calon pasangan Anda sudah mencapai batas (% orang). Silakan upgrade paket atau bagikan iklan ke 5 grup WhatsApp untuk mendapat +2 kesempatan menyukai.', v_max_allowed
                using errcode = 'P0001';
        end if;
    end if;

    return new;
end;
$$;

-- 3. Nonaktifkan pembatalan suka di sisi klien
drop policy if exists "likes_delete_own" on public.likes;

-- 4. RPC untuk mencatat progres pengiriman iklan ke grup WhatsApp (5 grup -> +2 kuota suka)
create or replace function public.record_whatsapp_share_bonus()
returns jsonb
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid uuid := auth.uid();
    v_progress integer;
    v_bonus integer;
    v_reward_granted boolean := false;
    v_reward_amount integer := 0;
    v_message text;
begin
    if v_uid is null then
        raise exception 'Sesi login diperlukan.';
    end if;

    select coalesce(wa_share_progress, 0), coalesce(bonus_like_quota, 0)
    into v_progress, v_bonus
    from public.profiles
    where id = v_uid
    for update;

    if not found then
        raise exception 'Profil tidak ditemukan.';
    end if;

    v_progress := v_progress + 1;
    if v_progress >= 5 then
        v_progress := 0;
        v_bonus := greatest(v_bonus, 0) + 2;
        v_reward_granted := true;
        v_reward_amount := 2;
    end if;

    update public.profiles
    set wa_share_progress = v_progress,
        bonus_like_quota = v_bonus,
        updated_at = now()
    where id = v_uid;

    if v_reward_granted then
        v_message := format('Alhamdulillah! Pengiriman ke 5 grup WhatsApp selesai. Anda mendapatkan +%s kesempatan menyukai calon pasangan (total bonus aktif: +%s).', v_reward_amount, v_bonus);
    else
        v_message := format('Tercatat kirim ke grup WhatsApp (%s/5). Kirim ke %s grup lagi untuk mendapatkan +2 kesempatan menyukai.', v_progress, 5 - v_progress);
    end if;

    return jsonb_build_object(
        'wa_share_progress', v_progress,
        'bonus_like_quota', v_bonus,
        'reward_granted', v_reward_granted,
        'reward_amount', v_reward_amount,
        'message', v_message
    );
end;
$$;

grant execute on function public.record_whatsapp_share_bonus() to authenticated;
