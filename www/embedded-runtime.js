const EMBEDDED_API_ORIGIN = "https://suneelkumar.pythonanywhere.com";

function embeddedRemoteUrl(value) {
    if (typeof value !== "string") return value;

    const trimmed = value.trim();
    if (!trimmed) return value;
    if (/^(?:https?:|data:|blob:|capacitor:)/i.test(trimmed)) return value;

    if (/^\/(?:api(?:\/|$)|download(?:\/|\?|$)|search(?:\/|\?|$)|logout(?:\/|\?|$)|login(?:\/|\?|$))/i.test(trimmed)) {
        return EMBEDDED_API_ORIGIN + trimmed;
    }

    if (/^api(?:\/|$)/i.test(trimmed)) {
        return EMBEDDED_API_ORIGIN + "/" + trimmed;
    }

    return value;
}

function rewriteRemoteValues(value) {
    if (typeof value === "string") return embeddedRemoteUrl(value);
    if (Array.isArray(value)) return value.map(rewriteRemoteValues);
    if (value && typeof value === "object") {
        for (const key of Object.keys(value)) {
            value[key] = rewriteRemoteValues(value[key]);
        }
    }
    return value;
}

const originalFetch = window.fetch.bind(window);
window.fetch = async function(input, options = {}) {
    let rewrittenInput = input;

    if (typeof rewrittenInput === "string") {
        rewrittenInput = embeddedRemoteUrl(rewrittenInput);
    } else if (rewrittenInput instanceof Request) {
        const rewritten = embeddedRemoteUrl(rewrittenInput.url);
        if (rewritten !== rewrittenInput.url) {
            rewrittenInput = new Request(rewritten, rewrittenInput);
        }
    }

    if (typeof rewrittenInput === "string" && rewrittenInput.startsWith(EMBEDDED_API_ORIGIN)) {
        options = { ...options, credentials: options.credentials || "include" };
    }

    const response = await originalFetch(rewrittenInput, options);
    const contentType = response.headers.get("content-type") || "";
    if (!contentType.includes("application/json")) return response;

    const payload = await response.clone().json().catch(() => null);
    if (payload === null) return response;

    const rewrittenPayload = rewriteRemoteValues(payload);
    const headers = new Headers(response.headers);
    headers.set("content-type", "application/json");

    return new Response(JSON.stringify(rewrittenPayload), {
        status: response.status,
        statusText: response.statusText,
        headers,
    });
};

if (window.XMLHttpRequest) {
    const originalOpen = XMLHttpRequest.prototype.open;
    XMLHttpRequest.prototype.open = function(method, url, ...rest) {
        return originalOpen.call(this, method, embeddedRemoteUrl(String(url)), ...rest);
    };

    const originalSend = XMLHttpRequest.prototype.send;
    XMLHttpRequest.prototype.send = function(body) {
        try {
            this.withCredentials = true;
        } catch (_) {}
        return originalSend.call(this, body);
    };
}

function patchUrlProperty(prototype, propertyName) {
    if (!prototype) return;
    const descriptor = Object.getOwnPropertyDescriptor(prototype, propertyName);
    if (!descriptor?.set) {
        const inherited = Object.getOwnPropertyDescriptor(prototype, propertyName);
        if (!inherited) return;
    }

    const setter = descriptor?.set;
    const getter = descriptor?.get;
    if (!setter || !getter) return;

    Object.defineProperty(prototype, propertyName, {
        configurable: true,
        enumerable: descriptor.enumerable,
        get: getter,
        set(value) {
            setter.call(this, embeddedRemoteUrl(value));
        },
    });
}

patchUrlProperty(HTMLImageElement.prototype, "src");
patchUrlProperty(HTMLMediaElement.prototype, "src");
patchUrlProperty(HTMLSourceElement.prototype, "src");
patchUrlProperty(HTMLAnchorElement.prototype, "href");
patchUrlProperty(HTMLLinkElement.prototype, "href");

const originalSetAttribute = Element.prototype.setAttribute;
Element.prototype.setAttribute = function(name, value) {
    if (typeof value === "string" && (name === "src" || name === "href" || name === "poster")) {
        value = embeddedRemoteUrl(value);
    }
    return originalSetAttribute.call(this, name, value);
};

function rewriteInlineStyles(root = document) {
    root.querySelectorAll("[style]").forEach(element => {
        if (!element.style?.backgroundImage) return;
        const matches = [...element.style.backgroundImage.matchAll(/url\(["']?(\/api\/[^"')]+)["']?\)/gi)];
        for (const match of matches) {
            element.style.backgroundImage = element.style.backgroundImage.replace(
                match[1],
                embeddedRemoteUrl(match[1])
            );
        }
    });
}

function rewriteExistingUrls(root = document) {
    root.querySelectorAll("[src], [href], [poster]").forEach(element => {
        for (const attribute of ["src", "href", "poster"]) {
            const value = element.getAttribute(attribute);
            if (!value) continue;
            const rewritten = embeddedRemoteUrl(value);
            if (rewritten !== value) element.setAttribute(attribute, rewritten);
        }
    });
    rewriteInlineStyles(root);
}

if (document.readyState === "loading") {
    document.addEventListener("DOMContentLoaded", () => rewriteExistingUrls());
} else {
    rewriteExistingUrls();
}

window.__EMBEDDED_API_ORIGIN__ = EMBEDDED_API_ORIGIN;
