// Supabase Edge Function: create-midtrans-payment
// Membuat transaksi Midtrans Snap (QRIS & Virtual Account) serta mendukung pengecekan status pembayaran.
// Env secrets yang wajib diatur:
// - SUPABASE_URL
// - SUPABASE_ANON_KEY
// - SUPABASE_SERVICE_ROLE_KEY
// - MIDTRANS_SERVER_KEY
// - MIDTRANS_IS_PRODUCTION ('true' atau 'false', default 'false' untuk Sandbox)

import { createClient } from "https://esm.sh/@supabase/supabase-js@2.45.4";

const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, x-client-info, apikey, content-type",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
};

type PaidTier = "member_50" | "member_100" | "member" | "vip";

const PLAN_PRICES: Record<PaidTier, { amount: number; label: string }> = {
  member_50: { amount: 50000, label: "Paket Member 50 Rb Sakinah" },
  member_100: { amount: 100000, label: "Paket Member 100 Rb Sakinah" },
  member: { amount: 200000, label: "Paket Member 200 Rb Sakinah" },
  vip: { amount: 500000, label: "Paket Member VIP 500 Rb Sakinah" },
};

const TIER_RANK: Record<string, number> = {
  free: 0,
  member_50: 1,
  member_100: 2,
  member: 3,
  vip: 4,
};

function jsonResponse(payload: unknown, status = 200) {
  return new Response(JSON.stringify(payload), {
    status,
    headers: { ...corsHeaders, "Content-Type": "application/json" },
  });
}

function normalizeStatus(transactionStatus: string, fraudStatus?: string): string {
  if (transactionStatus === "capture") {
    return fraudStatus === "challenge" ? "pending" : "capture";
  }
  if (["settlement", "pending", "deny", "cancel", "expire", "failure"].includes(transactionStatus)) {
    return transactionStatus;
  }
  return "pending";
}

Deno.serve(async (req) => {
  if (req.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }

  try {
    const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
    const supabaseAnonKey = Deno.env.get("SUPABASE_ANON_KEY") ?? "";
    const supabaseServiceRoleKey = Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
    const midtransServerKey = Deno.env.get("MIDTRANS_SERVER_KEY") ?? "";
    const isProduction = (Deno.env.get("MIDTRANS_IS_PRODUCTION") ?? "false").toLowerCase() === "true";

    if (!supabaseUrl || !supabaseServiceRoleKey || !midtransServerKey) {
      return jsonResponse(
        { error: "Konfigurasi server pembayaran belum lengkap. Hubungi admin Sakinah." },
        500,
      );
    }

    const authHeader = req.headers.get("Authorization");
    if (!authHeader) {
      return jsonResponse({ error: "Autentikasi diperlukan." }, 401);
    }

    const userClient = createClient(supabaseUrl, supabaseAnonKey, {
      global: { headers: { Authorization: authHeader } },
    });
    const adminClient = createClient(supabaseUrl, supabaseServiceRoleKey);

    const { data: authData, error: authError } = await userClient.auth.getUser();
    if (authError || !authData?.user) {
      return jsonResponse({ error: "Sesi pengguna tidak valid." }, 401);
    }

    const user = authData.user;
    const body = await req.json().catch(() => ({}));
    const midtransAuth = `Basic ${btoa(`${midtransServerKey}:`)}`;

    // Mode opsional: cek status langsung ke Midtrans API untuk order yang masih pending
    if (body?.action === "check_status") {
      const targetOrderId = typeof body.order_id === "string" ? body.order_id : null;
      const query = adminClient
        .from("payment_orders")
        .select("*")
        .eq("user_id", user.id)
        .order("created_at", { ascending: false })
        .limit(1);

      const { data: orders, error: fetchErr } = targetOrderId
        ? await adminClient
            .from("payment_orders")
            .select("*")
            .eq("user_id", user.id)
            .eq("order_id", targetOrderId)
            .limit(1)
        : await query;

      if (fetchErr || !orders || orders.length === 0) {
        return jsonResponse({ message: "Belum ada transaksi pembayaran.", updated: false });
      }

      const order = orders[0];
      if (order.status === "pending") {
        const apiBase = isProduction ? "https://api.midtrans.com" : "https://api.sandbox.midtrans.com";
        const statusRes = await fetch(`${apiBase}/v2/${encodeURIComponent(order.order_id)}/status`, {
          method: "GET",
          headers: {
            Accept: "application/json",
            Authorization: midtransAuth,
          },
        });

        if (statusRes.ok) {
          const midtransData = await statusRes.json();
          const newStatus = normalizeStatus(
            midtransData.transaction_status ?? "pending",
            midtransData.fraud_status,
          );

          await adminClient
            .from("payment_orders")
            .update({
              status: newStatus,
              payment_type: midtransData.payment_type ?? order.payment_type,
              raw_notification: midtransData,
            })
            .eq("id", order.id);

          if (newStatus === "settlement" || newStatus === "capture") {
            const { data: currentProfile } = await adminClient
              .from("profiles")
              .select("plan_tier")
              .eq("id", user.id)
              .single();

            const currentRank = TIER_RANK[currentProfile?.plan_tier ?? "free"] ?? 0;
            const targetRank = TIER_RANK[order.target_tier] ?? 0;
            if (targetRank > currentRank) {
              await adminClient
                .from("profiles")
                .update({ plan_tier: order.target_tier })
                .eq("id", user.id);
            }
          }

          return jsonResponse({
            order_id: order.order_id,
            status: newStatus,
            target_tier: order.target_tier,
            updated: true,
          });
        }
      }

      return jsonResponse({
        order_id: order.order_id,
        status: order.status,
        target_tier: order.target_tier,
        updated: false,
      });
    }

    // Mode utama: buat transaksi Midtrans Snap baru
    const targetTier = String(body?.target_tier ?? "").toLowerCase() as PaidTier;
    if (!(targetTier in PLAN_PRICES)) {
      return jsonResponse(
        { error: "Pilihan paket tidak valid. Pilih 'member_50', 'member_100', 'member', atau 'vip'." },
        400,
      );
    }

    const { data: profile, error: profileError } = await adminClient
      .from("profiles")
      .select("id, name, plan_tier")
      .eq("id", user.id)
      .single();

    if (profileError || !profile) {
      return jsonResponse({ error: "Profil pengguna tidak ditemukan." }, 404);
    }

    if ((TIER_RANK[profile.plan_tier] ?? 0) >= TIER_RANK[targetTier]) {
      return jsonResponse(
        { error: `Paket aktif Anda saat ini sudah ${profile.plan_tier.toUpperCase()}.` },
        400,
      );
    }

    const planInfo = PLAN_PRICES[targetTier];
    const shortRand = crypto.randomUUID().replace(/-/g, "").slice(0, 6).toUpperCase();
    const orderId = `SAKINAH-${targetTier.toUpperCase()}-${Date.now()}-${shortRand}`;

    const snapUrl = isProduction
      ? "https://app.midtrans.com/snap/v1/transactions"
      : "https://app.sandbox.midtrans.com/snap/v1/transactions";

    const snapPayload = {
      transaction_details: {
        order_id: orderId,
        gross_amount: planInfo.amount,
      },
      item_details: [
        {
          id: `sakinah-${targetTier}`,
          price: planInfo.amount,
          quantity: 1,
          name: planInfo.label,
        },
      ],
      customer_details: {
        first_name: profile.name,
        email: user.email ?? "peserta@sakinah.id",
      },
      // Aktifkan QRIS dan Virtual Account bank-bank utama di Indonesia
      enabled_payments: [
        "other_qris",
        "gopay",
        "shopeepay",
        "bca_va",
        "bni_va",
        "bri_va",
        "permata_va",
        "echannel",
        "cimb_va",
      ],
    };

    const snapRes = await fetch(snapUrl, {
      method: "POST",
      headers: {
        Accept: "application/json",
        "Content-Type": "application/json",
        Authorization: midtransAuth,
      },
      body: JSON.stringify(snapPayload),
    });

    const snapData = await snapRes.json();
    if (!snapRes.ok || !snapData?.token || !snapData?.redirect_url) {
      console.error("Midtrans Snap error:", snapData);
      return jsonResponse(
        { error: "Gagal membuat tautan pembayaran Midtrans. Silakan coba kembali." },
        502,
      );
    }

    const { error: insertError } = await adminClient.from("payment_orders").insert({
      order_id: orderId,
      user_id: user.id,
      target_tier: targetTier,
      amount: planInfo.amount,
      status: "pending",
      snap_token: snapData.token,
      snap_redirect_url: snapData.redirect_url,
    });

    if (insertError) {
      console.error("Failed to insert payment_order:", insertError);
      return jsonResponse({ error: "Gagal menyimpan catatan pesanan pembayaran." }, 500);
    }

    return jsonResponse({
      order_id: orderId,
      target_tier: targetTier,
      amount: planInfo.amount,
      status: "pending",
      snap_token: snapData.token,
      redirect_url: snapData.redirect_url,
    });
  } catch (err) {
    console.error("Unexpected error in create-midtrans-payment:", err);
    return jsonResponse({ error: "Terjadi kendala saat memproses pembayaran." }, 500);
  }
});
