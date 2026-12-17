(ns cljdoc.render.doc-toc
  "Extract and render a table of contents sidebar for article pages."
  (:require [clojure.string :as string])
  (:import [org.jsoup Jsoup]
           [org.jsoup.nodes Element]))

(defn- heading-level [^org.jsoup.nodes.Element el]
  (Integer/parseInt (subs (.tagName el) 1)))

(defn extract-headings
  "Parse rendered HTML and return a seq of heading maps for h2 and h3 elements.
  Text and id are taken from the heading's first <a> child (Flexmark output);
  when that anchor has no id (Asciidoc output), the heading's own id is used
  instead. Each map has :level (2 or 3), :text, and :id."
  [^String html-str]
  (let [doc (Jsoup/parseBodyFragment html-str)
        headings (->> (.select doc "h2, h3")
                      (keep (fn [^Element el]
                              (when-let [^Element anchor (.selectFirst el "a")]
                                (let [id (let [anchor-id (.attr anchor "id")]
                                           (if (string/blank? anchor-id)
                                             (.attr el "id")
                                             anchor-id))
                                      txt (.text anchor)]
                                  (when-not (or (string/blank? id)
                                                (empty? txt))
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
