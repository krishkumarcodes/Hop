(function() {
  if (window.__hopTapToLoadApplied) return;
  window.__hopTapToLoadApplied = true;
  var imgs = document.querySelectorAll("img");
  for (var i = 0; i < imgs.length; i++) {
    (function(img) {
      if (img.dataset.hopOrigSrc) return;
      var orig = img.getAttribute("src");
      if (!orig || orig.indexOf("data:image/svg") === 0) return;
      img.dataset.hopOrigSrc = orig;
      if (img.srcset) {
        img.dataset.hopOrigSrcset = img.srcset;
        img.removeAttribute("srcset");
      }
      img.removeAttribute("src");
      img.style.minWidth = img.style.minWidth || "48px";
      img.style.minHeight = img.style.minHeight || "36px";
      img.style.background = "rgba(128,128,128,0.16)";
      img.style.border = "1px dashed rgba(128,128,128,0.45)";
      img.alt = (img.alt ? img.alt + " " : "") + "[tap to load image]";
      img.addEventListener("click", function(ev) {
        if (img.dataset.hopOrigSrc) {
          ev.preventDefault();
          ev.stopPropagation();
          img.src = img.dataset.hopOrigSrc;
          if (img.dataset.hopOrigSrcset) img.srcset = img.dataset.hopOrigSrcset;
          delete img.dataset.hopOrigSrc;
          img.style.border = "";
          img.style.background = "";
        }
      }, true);
    })(imgs[i]);
  }
})();
