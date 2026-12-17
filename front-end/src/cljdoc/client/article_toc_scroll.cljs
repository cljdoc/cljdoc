(ns cljdoc.client.article-toc-scroll
  "Scroll-position synchronisation between an article's headings and its TOC sidebar.
  Article content is rendered from user-supplied Markdown/AsciiDoc, so headings
  can't be tagged with marker classes the way API pages tag .def-blocks. Instead
  each TOC entry is matched to its heading via the anchor id in the TOC link
  which the server (cljdoc.render.doc-toc) derives from the same headings."
  (:require [cljdoc.client.dom :as dom]
            [cljdoc.client.page :as page]
            [cljdoc.client.scroll-indicator :as scroll-indicator]))

(defn- heading-el-for-anchor
  "Return the h2/h3 element targeted by TOC anchor `el`, or nil.
  The href fragment points at an id which sits either on the heading itself
  (Asciidoc output) or on a first <a> child of the heading (flexmark Markdown
  output)."
  [el]
  (let [href (.getAttribute el "href")]
    (when (and href (.startsWith href "#"))
      (when-let [target (.getElementById js/document (subs href 1))]
        (let [heading-tags #{"H2" "H3"}]
          (cond
            (contains? heading-tags (.-tagName target))
            target

            (and (= "A" (.-tagName target))
                 (contains? heading-tags (.-tagName (.-parentElement target))))
            (.-parentElement target)))))))

(defn- init-scroll-indicator []
  (let [toc-scroll-view (dom/query ".js--namespace-contents-scroll-view")]
    (when toc-scroll-view
      (let [pairs (keep (fn [toc-item]
                          (when-let [heading (heading-el-for-anchor (dom/query "a" toc-item))]
                            {:heading heading
                             :toc-item toc-item}))
                        (dom/query-all ".toc-item" toc-scroll-view))]
        (scroll-indicator/init
         {:content-scroll-view (dom/query ".js--main-scroll-view")
          :nav-scroll-view toc-scroll-view
          :content-blocks (mapv :heading pairs)
          :nav-items (mapv :toc-item pairs)})))))

(defn init []
  (when (page/is-article)
    (init-scroll-indicator)))
