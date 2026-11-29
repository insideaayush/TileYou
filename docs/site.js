(function () {
  var clockTime = document.getElementById("clock-time");
  var clockWhen = document.getElementById("clock-when");
  var tileTime = document.getElementById("tile-time");
  var tileWhen = document.getElementById("tile-when");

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

  var openButton = document.getElementById("open-download");
  var dialog = document.getElementById("download-dialog");
  var closeButton = document.getElementById("close-download");
  var copyButton = document.getElementById("copy-sha");
  var sha = document.getElementById("sha");

  openButton.addEventListener("click", function () { dialog.showModal(); });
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

  function layoutSlides() {
    var mid = carousel.scrollLeft + carousel.clientWidth / 2;
    for (var i = 0; i < slides.length; i++) {
      var slide = slides[i];
      var center = slide.offsetLeft + slide.offsetWidth / 2;
      var dist = Math.abs(center - mid) / slide.offsetWidth;
      var scale = Math.max(0.74, 1.08 - dist * 0.3);
      slide.style.transform = "scale(" + scale.toFixed(3) + ")";
      slide.style.opacity = reduce ? "1" : String(Math.max(0.78, 1 - dist * 0.2));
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
    var amount = slide.offsetWidth + 22;
    carousel.scrollBy({
      left: event.key === "ArrowRight" ? amount : -amount,
      behavior: reduce ? "auto" : "smooth"
    });
  });

  window.addEventListener("resize", layoutSlides);
  layoutSlides();
})();
