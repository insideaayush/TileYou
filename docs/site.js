(function () {
  var clockTime = document.getElementById("clock-time");
  var clockWhen = document.getElementById("clock-when");
  var statusTime = document.getElementById("status-time");
  var liveLine = document.getElementById("live-line");
  var liveTile = document.querySelector(".live");
  var panorama = document.getElementById("panorama");
  var links = Array.prototype.slice.call(document.querySelectorAll(".pivot a"));
  var panels = Array.prototype.slice.call(document.querySelectorAll(".panel"));
  var faces = ["missed calls", "messages", "next event", "now playing", "a photo"];
  var face = 0;
  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  function pad(n) { return n < 10 ? "0" + n : String(n); }

  function paintClock() {
    var now = new Date();
    var hh = pad(now.getHours());
    var mm = pad(now.getMinutes());
    var time = hh + ":" + mm;
    var day = now.toLocaleDateString("en-US", { weekday: "long" }).toLowerCase();
    var date = now.toLocaleDateString("en-US", { month: "short", day: "numeric" }).toLowerCase();
    clockTime.textContent = time;
    clockWhen.textContent = day + "\n" + date;
    clockWhen.innerHTML = day + "<br>" + date;
    statusTime.textContent = time;
    statusTime.dateTime = now.toISOString();
  }

  paintClock();
  setInterval(paintClock, 1000);

  if (location.hash) {
    var opened = document.querySelector(location.hash);
    if (opened && opened.classList.contains("panel")) {
      panorama.scrollLeft = opened.offsetLeft;
      mark();
    }
  }

  function nextFace() {
    face = (face + 1) % faces.length;
    if (reduce) {
      liveLine.textContent = faces[face];
      return;
    }
    liveTile.classList.add("turning");
    window.setTimeout(function () {
      liveLine.textContent = faces[face];
      liveTile.classList.remove("turning");
    }, 180);
  }

  setInterval(nextFace, 2800);

  function mark() {
    var x = panorama.scrollLeft + 40;
    var current = panels[0];
    panels.forEach(function (panel) {
      if (panel.offsetLeft <= x) current = panel;
    });
    links.forEach(function (link) {
      link.classList.toggle("on", link.getAttribute("href") === "#" + current.id);
    });
  }

  links.forEach(function (link) {
    link.addEventListener("click", function (event) {
      var panel = document.querySelector(link.getAttribute("href"));
      if (!panel) return;
      event.preventDefault();
      panorama.scrollTo({ left: panel.offsetLeft, behavior: reduce ? "auto" : "smooth" });
    });
  });

  panorama.addEventListener("scroll", mark, { passive: true });

  document.addEventListener("keydown", function (event) {
    if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;
    var x = panorama.scrollLeft + 40;
    var index = 0;
    panels.forEach(function (panel, i) {
      if (panel.offsetLeft <= x) index = i;
    });
    var next = event.key === "ArrowRight" ? index + 1 : index - 1;
    if (next < 0 || next >= panels.length) return;
    event.preventDefault();
    panorama.scrollTo({ left: panels[next].offsetLeft, behavior: reduce ? "auto" : "smooth" });
  });
})();
