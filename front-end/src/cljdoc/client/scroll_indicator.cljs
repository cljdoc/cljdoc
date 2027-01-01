(ns cljdoc.client.scroll-indicator
  "Scroll-position synchronisation between a main content area and a
  secondary navigation sidebar.
  Shared by namespace pages (API defs, see client.namespace-scroll) and
  article pages (TOC, see cljdoc.client.article-toc-scroll).
  The provided content blocks and nav items must be index-aligned: the nav
  item at index i corresponds to the content block at index i."
  (:require [cljdoc.client.dom :as dom]))

(defn- is-elem-visible?
  "Is `el` currently visible within the scrollable `container`?"
  [container el]
  (let [{:keys [y height]} (.getBoundingClientRect el)
        etop y
        ebottom (+ etop height)
        cbottom (.-innerHeight js/window)
        ctop (- cbottom (.-clientHeight container))]
    (and (<= etop cbottom) (>= ebottom ctop))))

(defn init
  "Highlight the nav items whose content blocks are in view, keeping the
  highlighted nav item visible by scrolling the nav scroll view.
  Opts:
   :content-scroll-view scrollable element containing the main content
   :nav-scroll-view     scrollable element containing the nav items
   :content-blocks      index-aligned content elements
   :nav-items           index-aligned nav elements"
  [{:keys [content-scroll-view nav-scroll-view content-blocks nav-items]}]
  (let [draw-scroll-indicator
        (fn []
          (loop [ndx (count content-blocks)
                 in-indicator-block false
                 indicator-block-found false]
            (let [ndx (dec ndx)]
              (when (>= ndx 0)
                (let [content-el (get content-blocks ndx)
                      show-indicator? (and content-scroll-view
                                           nav-scroll-view
                                           (not indicator-block-found)
                                           (is-elem-visible? content-scroll-view content-el))
                      nav-item-el (get nav-items ndx)]
                  (if-not show-indicator?
                    (dom/remove-class nav-item-el "scroll-indicator")
                    (do
                      (dom/add-class nav-item-el "scroll-indicator")
                      (cond
                        (zero? ndx)
                        (set! nav-scroll-view.scrollTop 1)

                        (not (is-elem-visible? nav-scroll-view nav-item-el))
                        (.scrollIntoView nav-item-el))))
                  (recur ndx
                         show-indicator?
                         (or indicator-block-found
                             (and (not show-indicator?) in-indicator-block))))))))]
    (when content-scroll-view
      (.addEventListener content-scroll-view "scroll" draw-scroll-indicator))

    (draw-scroll-indicator)))
