export default {
  async fetch(request, env) {
    const corsHeaders = {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "POST, GET, OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type, X-App-Secret",
    };

    if (request.method === "OPTIONS") {
      return new Response(null, { headers: corsHeaders });
    }

    if (request.method === "GET") {
      return new Response("ImagineStudio Cloudflare Worker is Online!", {
        status: 200,
        headers: corsHeaders,
      });
    }

    if (request.headers.get("X-App-Secret") !== "apna-secret-code-123") {
      return new Response("Unauthorized", { status: 401, headers: corsHeaders });
    }

    try {
      const { prompt, width = 1024, height = 1024, seed } = await request.json();

      const form = new FormData();
      form.append("prompt", prompt);
      form.append("width", String(width));
      form.append("height", String(height));
      if (seed !== undefined && seed !== null) {
        form.append("seed", String(seed));
      }

      const formResponse = new Response(form);
      const result = await env.AI.run("@cf/black-forest-labs/flux-2-klein-4b", {
        multipart: {
          body: formResponse.body,
          contentType: formResponse.headers.get("content-type"),
        },
      });

      if (result && result.image) {
        const binary = Uint8Array.from(atob(result.image), (c) => c.charCodeAt(0));
        return new Response(binary, {
          headers: { ...corsHeaders, "Content-Type": "image/jpeg" },
        });
      }

      return new Response(result, {
        headers: { ...corsHeaders, "Content-Type": "image/png" },
      });
    } catch (err) {
      return new Response(JSON.stringify({ error: err.message }), {
        status: 500,
        headers: { ...corsHeaders, "Content-Type": "application/json" },
      });
    }
  },
};
