const EMBEDDED_API_ORIGIN = "https://suneelkumar.pythonanywhere.com";

function embeddedRemoteUrl(value) {
    if (typeof value !== "string") return value;
    const trimmed = value.trim();
    if (/^(https?:|data:|blob:|capacitor:)/i.test(trimmed)) return value;
    if (trimmed.startsWith("/static/") || trimmed === "/static") return value;

    if (trimmed.startsWith("/api/") || trimmed.startsWith("/download") ||
        trimmed === "/api/me" || trimmed === "/logout" ||
        trimmed.startsWith("/api/")) {
        return EMBEDDED_API_ORIGIN + trimmed;
    }

    if (/^api(?:\/|$)/.test(trimmed)) {
        return EMBEDDED_API_ORIGIN + "/" + trimmed;
    }

    return value;
}

const originalFetch = window.fetch.bind(window);
window.fetch = function(input, options = {}) {
    if (typeof input === "string") {
        input = embeddedRemoteUrl(input);
    } else if (input instanceof Request) {
        const rewritten = embeddedRemoteUrl(input.url);
        if (rewritten !== input.url) {
            input = new Request(rewritten, input);
        }
    }

    if (typeof input === "string" && input.startsWith(EMBEDDED_API_ORIGIN)) {
        options = { ...options, credentials: options.credentials || "include" };
    }
    return originalFetch(input, options);
};

const originalSetAttribute = Element.prototype.setAttribute;
Element.prototype.setAttribute = function(name, value) {
    if ((name === "src" || name === "href") && typeof value === "string") {
        value = embeddedRemoteUrl(value);
    }
    return originalSetAttribute.call(this, name, value);
};

function rewriteExistingUrls(root = document) {
    root.querySelectorAll("[src]").forEach(el => {
        const value = el.getAttribute("src");
        const rewritten = embeddedRemoteUrl(value);
        if (rewritten !== value) el.setAttribute("src", rewritten);
    });
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => rewriteExistingUrls());
} else {
    rewriteExistingUrls();
}
