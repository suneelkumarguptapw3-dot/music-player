const search_results = document.querySelector(".search-results");
const search_input = document.getElementById("search-input");
const search_container = document.querySelector(".search-container");

let search_timeout;

function f(query) {
    search_results.innerHTML = "";

    if (!query.trim()) return;

    create_track_grid(
        `/search?q=${encodeURIComponent(query)}`,
        search_results
    );
}

search_input.addEventListener("input", (event) => {
    clearTimeout(search_timeout);
    search_results.innerHTML = "";
    const query = event.target.value;

    search_timeout = setTimeout(() => {
        f(query);
    }, 200);
});

search_input.addEventListener("focusin", () => {
    search_container.classList.add("focused");
});

search_input.addEventListener("focusout", () => {
    setTimeout(() => {
        search_container.classList.remove("focused");
    }, 100);

    clearTimeout(search_timeout);
    search_input.value = "";
    search_results.innerHTML = "";
});