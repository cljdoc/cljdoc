(ns cljdoc.render.doc-toc
  "Extract and render a table of contents sidebar for article pages."
  (:require [clojure.string :as str])
  (:import [org.jsoup Jsoup]
           [org.jsoup.nodes TextNode Element]))

(defn- heading-level [^Element el]
  (Integer/parseInt (subs (.tagName el) 1)))

(defn- children [^Element el]
  (.childNodes el))

(defn deep-extract-text
  [^Element node]
  (->> node
       (tree-seq children children)
       (filter #(instance? TextNode %))
       (map (fn [^TextNode e] (.text e)))
       (str/join)))

(defn extract-headings
  "Parse rendered HTML and return a seq of heading maps for h2 and h3 elements.
  Text and id are taken from the heading's first <a> child (Flexmark output), or
  heading's own id when that anchor has no id (Asciidoc output). Each map has
  :level (2 or 3), :text, and :id."
  [^String html-str]
  (let [doc (Jsoup/parseBodyFragment html-str)
        headings (->> (.select doc "h2, h3")
                      (keep (fn [^Element el]
                              (when-let [^Element anchor (.selectFirst el "a")]
                                (let [id (or (not-empty (.attr anchor "id")) ; Flexmark
                                             (.attr el "id")) ; Asciidoc
                                      txt (deep-extract-text el)]
                                  (when-not (or (str/blank? id)
                                                (str/blank? txt))
                                    {:level (heading-level el)
                                     :text  txt
                                     :id    id})))))
                      vec)]
    headings))

(defn toc-list
  "Render a list of headings as a Hiccup sidebar component.
  Modelled after cljdoc.render.api/definitions-list."
  [headings]
  [:div.pb4
   [:ul.list.pl0
    (for [{:keys [level text id]} headings]
      [:li.toc-item
       [:a.link.dim.blue.dib.pa1.pl0
        {:href  (str "#" id)
         :style {:margin-left (str (* (- level 2) 14) "px")}}
        text]])]])
