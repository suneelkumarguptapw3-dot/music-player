
const menu_template = document.getElementById("context-menu-template");


document.addEventListener("click", close_menu);
window.addEventListener("scroll", close_menu, true); // true also catches the scrolling .tracks row

const playlist1 = create_track_grid("/api/recent/tracks?start=0&end=9", document.querySelector(".recent"),document.getElementById("play-recent-all"))
const playlist2 = create_track_grid("/api/tracks?start=0&end=32", document.querySelector(".tracks"), document.getElementById("play-tracks-all"))
const playlist3 = create_album_grid("/api/album?start=0&end=35", document.querySelector(".albums"))
const playlist4 = create_track_grid("/api/history/tracks?start=0&end=9", document.querySelector(".continue-listening"),document.getElementById("play-continue-listening-all"))




window.parent["home_page"] = document;
window.parent.addEventListener("load", () => {
    document.body.style.setProperty('--bg-url', `url('${window.parent.bg_img || "/static/image.jpeg"}')`);

});
document.body.style.setProperty('--bg-url', `url('${window.parent.bg_img || "/static/image.jpeg"}')`);
