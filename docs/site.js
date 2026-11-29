(function () {
  var clockTime = document.getElementById("clock-time");
  var clockWhen = document.getElementById("clock-when");
  var tileTime = document.getElementById("tile-time");
  var tileWhen = document.getElementById("tile-when");
  var liveLine = document.getElementById("live-line");
  var liveTile = document.querySelector(".live");
  var faces = ["Missed calls", "Messages", "Next event", "Now playing", "A photo"];
  var face = 0;
  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  function pad(n) { return n < 10 ? "0" + n : String(n); }

  function paintClock() {
    var now = new Date();
    var time = pad(now.getHours()) + ":" + pad(now.getMinutes());
    var day = now.toLocaleDateString("en-US", { weekday: "long" }).toLowerCase();
    var date = now.toLocaleDateString("en-US", { month: "short", day: "numeric" }).toLowerCase();
    var when = day + "<br>" + date;
    clockTime.textContent = time;
    tileTime.textContent = time;
    clockWhen.innerHTML = when;
    tileWhen.innerHTML = when;
  }

  paintClock();
  setInterval(paintClock, 1000);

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
    }, 160);
  }

  setInterval(nextFace, 2800);
})();
