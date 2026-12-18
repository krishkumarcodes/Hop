(function() {
  try {
    function cleanText(el) {
      return (el.innerText || el.textContent || "").replace(/\s+\n/g, "\n").trim();
    }

    var titleEl = document.querySelector("h1") || document.querySelector("title");
    var title = titleEl ? (titleEl.innerText || document.title || "").trim() : (document.title || "");

    var bylineEl = document.querySelector("[rel='author'], .author, .byline, meta[name='author']");
    var byline = bylineEl ? (bylineEl.content || bylineEl.innerText || "").trim() : "";

    var siteMeta = document.querySelector("meta[property='og:site_name']");
    var siteName = siteMeta ? (siteMeta.content || "").trim() : location.hostname.replace(/^www\./, "");

    var candidates = [];
    var blocks = document.querySelectorAll("article, main, [role='main'], .post-content, .article-body, .entry-content, div, section");
    for (var i = 0; i < blocks.length; i++) {
      var node = blocks[i];
      if (/nav|footer|header|aside|sidebar|comment|menu|ad/i.test((node.className || "") + " " + (node.id || ""))) {
        continue;
      }
      var paragraphs = node.querySelectorAll("p");
      var score = 0;
      for (var j = 0; j < paragraphs.length; j++) {
        var txt = (paragraphs[j].innerText || "").trim();
        if (txt.length > 40) {
          score += Math.min(txt.length, 400);
        }
      }
      if (node.tagName === "ARTICLE" || node.tagName === "MAIN") score *= 1.4;
      if (score > 120) {
        candidates.push({ node: node, score: score });
      }
    }

    candidates.sort(function(a, b) { return b.score - a.score; });
    var root = candidates.length > 0 ? candidates[0].node : document.body;

    var parts = [];
    var readableNodes = root.querySelectorAll("h1, h2, h3, h4, p, blockquote, pre, li");
    var seen = new Set();
    for (var k = 0; k < readableNodes.length; k++) {
      var el = readableNodes[k];
      var text = cleanText(el);
      if (text.length < 15 && el.tagName === "P") continue;
      if (!text || seen.has(text)) continue;
      seen.add(text);
      var tag = el.tagName.toLowerCase();
      if (tag === "h1" || tag === "h2" || tag === "h3" || tag === "h4") {
        parts.push("## " + text);
      } else if (tag === "blockquote") {
        parts.push("> " + text);
      } else if (tag === "pre") {
        parts.push("```\n" + text + "\n```");
      } else if (tag === "li") {
        parts.push("• " + text);
      } else {
        parts.push(text);
      }
    }

    var content = parts.join("\n\n");
    if (content.length < 80) {
      content = cleanText(document.body);
    }

    return JSON.stringify({
      title: title || document.title || location.hostname,
      byline: byline,
      siteName: siteName,
      content: content
    });
  } catch (e) {
    return JSON.stringify({
      title: document.title || location.hostname,
      byline: "",
      siteName: location.hostname,
      content: (document.body && document.body.innerText) ? document.body.innerText : ""
    });
  }
})();
