(function () {
  var clockTime = document.getElementById("clock-time");
  var clockWhen = document.getElementById("clock-when");
  var tileTime = document.getElementById("tile-time");
  var calWeek = document.getElementById("cal-week");
  var calDay = document.getElementById("cal-day");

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
    calWeek.textContent = now.toLocaleDateString("en-US", { weekday: "short" }).toLowerCase();
    calDay.textContent = String(now.getDate());
  }

  paintClock();
  setInterval(paintClock, 1000);

  var dialog = document.getElementById("download-dialog");
  document.querySelectorAll("[data-open-download]").forEach(function (button) {
    button.addEventListener("click", function () { dialog.showModal(); });
  });
  var closeButton = document.getElementById("close-download");
  var copyButton = document.getElementById("copy-sha");
  var sha = document.getElementById("sha");

  closeButton.addEventListener("click", function () { dialog.close(); });
  dialog.addEventListener("click", function (event) {
    var rect = dialog.getBoundingClientRect();
    var inside = event.clientX >= rect.left && event.clientX <= rect.right &&
      event.clientY >= rect.top && event.clientY <= rect.bottom;
    if (!inside) dialog.close();
  });

  copyButton.addEventListener("click", function () {
    var text = sha.textContent.replace(/\s+/g, "");
    var done = function () {
      copyButton.textContent = "Copied";
      window.setTimeout(function () { copyButton.textContent = "Copy"; }, 1600);
    };
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text).then(done, selectSha);
    } else {
      selectSha();
    }
  });

  function selectSha() {
    var range = document.createRange();
    range.selectNodeContents(sha);
    var selection = window.getSelection();
    selection.removeAllRanges();
    selection.addRange(range);
  }

  var carousel = document.getElementById("carousel");
  var slides = carousel.querySelectorAll(".slide");
  var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
  var wide = window.matchMedia("(min-width: 880px)");

  function layoutSlides() {
    var mid = carousel.scrollLeft + carousel.clientWidth / 2;
    for (var i = 0; i < slides.length; i++) {
      var slide = slides[i];
      if (wide.matches) {
        slide.style.transform = "none";
        slide.style.opacity = "1";
        slide.style.zIndex = "1";
        continue;
      }
      var center = slide.offsetLeft + slide.offsetWidth / 2;
      var dist = Math.abs(center - mid) / slide.offsetWidth;
      var scale = Math.max(0.94, 1 - dist * 0.06);
      slide.style.transform = "scale(" + scale.toFixed(3) + ")";
      slide.style.opacity = reduce ? "1" : String(Math.max(0.96, 1 - dist * 0.04));
      slide.style.zIndex = String(100 - Math.round(dist * 10));
    }
  }

  var ticking = false;
  carousel.addEventListener("scroll", function () {
    if (ticking) return;
    ticking = true;
    requestAnimationFrame(function () {
      layoutSlides();
      ticking = false;
    });
  }, { passive: true });

  carousel.addEventListener("keydown", function (event) {
    if (event.key !== "ArrowRight" && event.key !== "ArrowLeft") return;
    event.preventDefault();
    var slide = slides[0];
    var amount = slide.offsetWidth + 10;
    carousel.scrollBy({
      left: event.key === "ArrowRight" ? amount : -amount,
      behavior: reduce ? "auto" : "smooth"
    });
  });

  wide.addEventListener("change", layoutSlides);
  window.addEventListener("resize", layoutSlides);
  layoutSlides();

  var starCount = document.getElementById("star-count");
  fetch("https://api.github.com/repos/insideaayush/TileYou", {
    headers: { Accept: "application/vnd.github+json" }
  }).then(function (response) {
    return response.ok ? response.json() : null;
  }).then(function (data) {
    if (!data || typeof data.stargazers_count !== "number") return;
    starCount.textContent = String(data.stargazers_count);
    starCount.hidden = false;
  }).catch(function () {});
})();
