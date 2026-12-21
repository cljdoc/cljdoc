(ns cljdoc.render.layout
  "Components to layout cljdoc pages"
  (:require [cljdoc-shared.proj :as proj]
            [cljdoc.config :as config]
            [cljdoc.render.assets :as assets]
            [cljdoc.render.components :as components]
            [cljdoc.render.links :as links]
            [cljdoc.server.routes :as routes]
            [cljdoc.util.scm :as scm]
            [clojure.string :as string]
            [hiccup.page]
            [hiccup2.core :as hiccup]
            [ring.util.codec :as ring-codec]))

(defn highlight-js-customization []
  ;; copyButtonPlugin and mergeHTMLPlugin exposed as global for use here by front-end index.cljs
  [:script
   (hiccup/raw
    "hljs.configure({ignoreUnescapedHTML: true});
     hljs.addPlugin(copyButtonPlugin);
     hljs.addPlugin(mergeHTMLPlugin);
     hljs.registerAliases(['cljs','cljc','bb'], { languageName: 'clojure' });
     hljs.highlightAll();")])

(defn highlight-js []
  [:div
   (apply hiccup.page/include-js (assets/js :highlightjs))
   (highlight-js-customization)])

(defn mathjax2-customizations [opts]
  [:script {:type "text/x-mathjax-config"}
   (hiccup/raw
    (->> ["MathJax.Hub.Config({"
          (format "  showMathMenu: %s," (:show-math-menu opts))
          "  messageStyle: 'none',"
          "  tex2jax: {"
          "    inlineMath: [['\\\\(', '\\\\)']],"
          "    displayMath: [['\\\\[', '\\\\]']],"
          "    ignoreClass: 'nostem|nolatexmath'"
          "  },"
          "  asciimath2jax: {"
          "    delimiters: [['\\\\$', '\\\\$']],"
          "    ignoreClass: 'nostem|noasciimath'"
          "  },"
          "  TeX: { equationNumbers: { autoNumber: 'none' },"
          " }"
          "})"
          ""
          "MathJax.Hub.Register.StartupHook('AsciiMath Jax Ready', function () {"
          "  MathJax.InputJax.AsciiMath.postfilterHooks.Add(function (data, node) {"
          "    if ((node = data.script.parentNode) && (node = node.parentNode) && node.classList.contains('stemblock')) {"
          "      data.math.root.display = 'block'"
          "    }"
          "    return data"
          "  })"
          "})"]
         (string/join "\n")))])

(defn add-requested-features [features]
  (when (:mathjax features)
    (list (mathjax2-customizations {:show-math-menu true})
          (apply hiccup.page/include-js (assets/js :mathjax)))))

(defn generic-description
  "Returns a generic description of a project."
  [{:keys [version] :as version-entity}]
  (format "Documentation for %s v%s on cljdoc." (proj/clojars-id version-entity) version))

(defn description
  "Return a string to be used as description meta tag for a given project's documentation pages."
  [version-entity]
  (str (generic-description version-entity)
       " "
       "A website that builds and hosts documentation for Clojure/Script libraries."))

(defn artifact-description
  "Return a string to be used as description meta tag for a given project's documentation pages.

  This description is same as the description in project's pom.xml file."
  [version-entity artifact-desc]
  (str (proj/clojars-id version-entity) ": " artifact-desc " " (generic-description version-entity)))

(defn no-js-warning
  "A small development utility component that will show a warning when
  the browser can't retrieve the application's JS sources."
  [opts]
  [:div.fixed.left-0.right-0.bottom-0.bg-washed-red.code.b--light-red.bw3.ba.dn
   {:data-id "no-js-warning"}
   [:script
    (hiccup/raw (str "fetch(\"" (get (:static-resources opts) "/cljdoc.js")) "\").then(e => e.status === 200 ? null : document.querySelector('[data-id=\"no-js-warning\"]').classList.remove('dn'))")]
   [:p.ph4 "Could not find JavaScript assets, please refer to " [:a.fw7.link {:href (links/github-url :running-locally)} "the documentation"] " for how to build JS assets."]])

(defn page [opts contents]
  (hiccup/html {:mode :html}
               (hiccup.page/doctype :html5)
               [:html {}
                [:head
                 [:title (:title-attributes opts) (:title opts)]
                 [:meta {:charset "utf-8"}]
                 [:meta {:content (:description opts) :name "description"}]

                 ;; Google / Search Engine Tags
                 [:meta {:content (:title opts) :itemprop "name"}]
                 [:meta {:content (:description opts) :itemprop "description"}]
                 [:meta {:content (str "https://cljdoc.org"
                                       (get (:static-resources opts) "/cljdoc-logo-square.png"))
                         :itemprop "image"}]

                 ;; OpenGraph Meta Tags (should work for Twitter/Facebook)
                 ;; TODO [:meta {:content "" :property "og:url"}]
                 [:meta {:content "website" :property "og:type"}]
                 [:meta {:content (:title opts) :property "og:title"}]
                 [:meta {:content (:description opts) :property "og:description"}]
                 (when (:id (:og-img-data opts))
                   [:meta {:content (str "https://dynogee.com/gen?"
                                         (->> (:og-img-data opts)
                                              (keep (fn [[k v]]
                                                      (when (string? v)
                                                        (str (name k) "=" (ring-codec/url-encode v)))))
                                              (string/join "&")))
                           :property "og:image"}])
                 [:meta {:name "twitter:card" :content "summary_large_image"}]

                 ;; Canonical URL
                 (when-let [url (:canonical-url opts)]
                   (assert (string/starts-with? url "/"))
                   [:link {:rel "canonical" :href (str "https://cljdoc.org" url)}]); TODO read domain from config

                 [:link {:rel  "icon" :type "image/x-icon" :href (get (:static-resources opts) "/favicon.ico")}]

                 ;; Open Search
                 [:link {:rel  "search" :type "application/opensearchdescription+xml"
                         :href "/opensearch.xml" :title "cljdoc"}]

                 [:meta {:name "viewport" :content "width=device-width, initial-scale=1"}]
                 (hiccup.page/include-css (get (:static-resources opts) "/tachyons.css"))
                 (hiccup.page/include-css (get (:static-resources opts) "/cljdoc.css"))]
                [:body
                 [:div.sans-serif
                  contents]
                 (when (not= :prod (config/profile))
                   (no-js-warning opts))
                 [:div {:data-id "cljdoc-switcher"}]
                 [:script {:src (get (:static-resources opts) "/cljdoc.js")}]
                 (highlight-js)
                 (add-requested-features (:page-features opts))]]))

(defn sidebar-title
  ([title]
   (sidebar-title title {:separator-line? true}))
  ([title {:keys [separator-line?]}]
   [:h4.relative.ttu.f7.fw5.mt1.mb2.tracked.gray
    (when separator-line?
      ;; .nl4 and .nr4 are negative margins based on the global padding used in the sidebar
      [:hr.absolute.left-0.right-0.nl3.nr3.nl4-ns.nr4-ns.b--solid.b--black-10])
    ;; again negative margins are used to make the background reach over the text container
    [:span.relative.nl2.nr2.ph2.bg-white title]]))

(defn- kbd [key-seq]
  [:span
   (->> key-seq
        (mapv (fn [key]
                (let [attrs (cond-> {:style "cursor: default; min-width: 0.75rem;"}
                              (= :modifier key) (assoc :data-id "cljdoc-js--modifier-key"))
                      key (if (= :modifier key) "Ctrl" key)]
                  [:kbd.dib.mid-gray.bw1.b--solid.b--light-silver.bg-light-gray.br2.pv1.ph2.sans-serif.lh-solid.v-mid.tc.f6
                   attrs key])))
        (interpose [:span.pa1.code "+"]))])

(defn- meta-icon
  "See cljdoc.css svg.button for color, hover color"
  []
  [:svg.ma3.fixed.right-0.bottom-0.pointer.dn.db-ns
   {:data-id "cljdoc-js--meta-icon"
    :viewBox "0 0 20 20"
    :width 48
    :height 48
    :class "button"}
   [:path
    {:d
     "M10 20a10 10 0 1 1 0-20 10 10 0 0 1 0 20zM7.88 7.88l-3.54 7.78 7.78-3.54 3.54-7.78-7.78 3.54zM10 11a1 1 0 1 1 0-2 1 1 0 0 1 0 2z"}]])

(defn- meta-popup []
  [:div.ma3.pa3.ba.br3.bw1.b--blue.fixed.right-0.bottom-0.bg-white.dn
   {:data-id "cljdoc-js--meta-dialog" :style "width:20rem"}
   [:p.ma0
    [:b "cljdoc"]
    " builds & hosts documentation for Clojure/Script libraries"]
   [:div.mt3
    [:span.tracked
     "Keyboard shortcuts"]
    [:div.overflow-auto
     [:table.w-auto
      [:tbody.lh-copy
       (for [[key-seq help] [[[:modifier "k"] "Jump to recent docs"]
                             [["←"]           "Move to previous article"]
                             [["→"]           "Move to next article"]
                             [[:modifier "/"] "Jump to the search field"]]]
         [:tr
          [:td.nowrap.tl.gray (kbd key-seq)]
          [:td.pl2.tl help]])]]]]
   (into [:div.mv3]
         (map (fn [[description link]]
                (components/link-button {:href link :class "db"} description))
              [["Raise an issue" (links/github-url :issues)]
               ["Browse cljdoc source" (links/github-url :home)]
               ["Chat on Slack" (links/slack)]]))
   [:a.link.white.bg-blue.ph2.pv1.br2.pointer.hover-bg-dark-blue.fr.f6.lh-copy {:data-id "cljdoc-js--meta-close"}
    "× close"]])

(defn meta-info-dialog []
  [:div
   (meta-icon)
   (meta-popup)])

(def home-link
  [:a {:href "/"}
   [:span.link.dib.v-mid.mr3.pv1.ph2.ba.hover-blue.br1.ttu.b.silver.tracked
    {:style "font-size:10px"}
    "cljdoc"]])

(defn top-bar-generic []
  [:nav.pv2.ph3.pv3-ns.ph4-ns.bb.b--black-10.flex.items-center home-link])

(defn top-bar [{:keys [version-entity scm-url]}]
  [:nav.pv2.ph3.pv3-ns.ph4-ns.bb.b--black-10.flex.items-center.bg-white.flex.items-center
   [:a.dib.link.dim.black.b.f6.mr3 {:href (routes/url-for :artifact/version :path-params version-entity)}
    (proj/clojars-id version-entity)]
   [:a.dib.link.dim.gray.f6.mr3
    {:href (routes/url-for :artifact/index :path-params version-entity)}
    (:version version-entity)]
   home-link
   [:div.tr.flex.items-center.justify-end
    {:style {:flex-grow 1}}
    [:form.dn.dib-ns.mr3 {:action "/api/request-build2" :method "POST"}
     [:input.pa2.mr2.br2.ba.outline-0.blue {:type "hidden" :name "project" :value (str (:group-id version-entity) "/" (:artifact-id version-entity))}]
     [:input.pa2.mr2.br2.ba.outline-0.blue {:type "hidden" :name "version" :value (:version version-entity)}]
     [:input.f7.white.hover-near-white.outline-0.bn.bg-white {:type "submit" :value "rebuild"}]]
    (cond
      (and scm-url (scm/http-uri scm-url))
      [:a.link.dim.gray.f6.tr.flex.items-center
       {:href (scm/http-uri scm-url)}
       [:div.dib.w1.h1.mr2 (scm/icon-img scm-url)]
       [:span.v-mid.dib-ns.dn (scm/coordinate (scm/http-uri scm-url))]]

      (and scm-url (scm/fs-uri scm-url))
      [:span.f6 (scm/fs-uri scm-url)]

      :else
      [:a.f6.link.blue {:href (links/github-url :userguide/scm-faq)} "SCM info missing"])]
   ;; Top bar button to restore a hidden secondary (vars / On This Page) sidebar.
   ;; Only shown while a desktop visitor chose to hide the sidebar.
   [:button.bn.bg-transparent.outline-0.pointer.dim.gray.f6.ml3.pa0.v-mid.dn.flex-ns.items-center
    {:id "cljdoc-js--secondary-sidebar-restore"
     :style "display: none;"
     :title "Show secondary sidebar"}
    [:svg {:width "14" :height "14" :viewBox "0 0 20 20" :fill "currentColor" :aria-hidden "true"}
     [:rect {:x 14 :y 4 :width 5 :height 12}]
     [:rect {:x 1 :y 4 :width 11 :height 12 :opacity "0.4"}]]]])

(def secondary-sidebar-controls
  "Buttons controlling the placement of the secondary sidebar (vars/toc)."
  [:div.justify-end.mb2.dn.flex-ns
   {:id "cljdoc-js--secondary-sidebar-controls"
    :data-placement "left"}
   [:button.bn.bg-transparent.outline-0.pa1.pointer.v-mid.gray.hover-blue
    {:id "cljdoc-js--secondary-sidebar-pin-left"
     :data-placement "left"
     :title "Pin to the left of the content"}
    [:svg {:width "14" :height "14" :viewBox "0 0 20 20" :fill "currentColor" :aria-hidden "true"}
     [:rect {:x 1 :y 4 :width 5 :height 12}]
     [:rect {:x 8 :y 4 :width 11 :height 12 :opacity "0.4"}]]]
   [:button.bn.bg-transparent.outline-0.pa1.pointer.v-mid.gray.hover-blue
    {:id "cljdoc-js--secondary-sidebar-pin-right"
     :data-placement "right"
     :title "Pin to the right of the content"}
    [:svg {:width "14" :height "14" :viewBox "0 0 20 20" :fill "currentColor" :aria-hidden "true"}
     [:rect {:x 14 :y 4 :width 5 :height 12}]
     [:rect {:x 1 :y 4 :width 11 :height 12 :opacity "0.4"}]]]
   [:button.bn.bg-transparent.outline-0.pa1.pointer.v-mid.gray.hover-blue
    {:id "cljdoc-js--secondary-sidebar-hide"
     :title "Hide this sidebar"}
    [:svg {:width "14" :height "14" :viewBox "0 0 20 20" :fill "currentColor" :aria-hidden "true"}
     [:rect {:x 1 :y 4 :width 18 :height 12 :opacity "0.4"}]
     [:line {:x1 2 :y1 17 :x2 18 :y2 3 :stroke "currentColor" :stroke-width "2"}]]]])

;; Responsive Layout -----------------------------------------------------------

(def r-main-container
  "Everything that's rendered on cljdoc goes into this container.

  On desktop screens it fills the viewport forcing child nodes
  to scroll. On smaller screens it grows with the content allowing
  Safari to properly condense the URL bar when scrolling.

  In contrast if the container was fixed on mobile as well Safari
  would perceive the scroll events as if the user scrolled in a
  smaller portion of the UI.

  While `height: 100vh` would also work on desktop screens there are some
  known issues around [using viewport height units on mobile](https://nicolas-hoizey.com/2015/02/viewport-height-is-taller-than-the-visible-part-of-the-document-in-some-mobile-browsers.html)."
  :div.flex.flex-column.fixed-ns.bottom-0.left-0.right-0.top-0)

(def r-sidebar-container
  :nav.js--main-sidebar.w5.pa3.pa4-ns.br.b--black-10.db-ns.dn.overflow-y-scroll.border-box.flex-shrink-0)

(def r-api-sidebar-container
  :div.js--namespace-contents-scroll-view.w5.pa3.pa4-ns.br.b--black-10.db-ns.dn.overflow-y-scroll.flex-shrink-0)

(def r-content-container
  :div.js--main-scroll-view.db-ns.ph3.pl5-ns.pr4-ns.flex-grow-1.overflow-y-scroll)

(def r-top-bar-container
  "Additional wrapping to make the top bar responsive

  On small screens we render the top bar and mobile navigation as a
  `fixed` div so that the main container can be scrolled without the
  navigation being scrolled out of view.

  On regular sized screens we use the default positioning setting of
  `static` so that the top bar is rendered as a row of the main
  container.

  The z-index `z-3` setting is necessary to ensure `fixed` elements
  appear above other elements"
  :div.fixed.top-0.left-0.right-0.static-ns.flex-shrink-0.z-3)

(def mobile-nav-spacer
  "Spacer so fixed navigation elements don't overlap content
  This is only needed on small screens so `dn-ns` hides it
  on non-small screens

  The height has been found by trial and error."
  [:div.bg-blue.dn-ns.pt4.tc
   {:style {:height "5.2rem"}}
   ;; TODO render different fun messages for each request
   [:span.b.white.mt3 "Liking cljdoc? Tell your friends :D"]])

(defn layout
  [{:keys [top-bar
           main-sidebar-contents
           vars-sidebar-contents
           content]}]
  [r-main-container
   [r-top-bar-container
    top-bar
    [:div#cljdoc-js--mobile-nav.dn-ns]]
   mobile-nav-spacer
   [:div.flex.flex-row
    ;; Without min-height: 0 the sidebar and main content area won't
    ;; be scrollable in Firefox, see this SO comment:
    ;; https://stackoverflow.com/q/44948158/#comment76873071_44948158
    {:style {:min-height 0}}
    (into [r-sidebar-container] main-sidebar-contents)
    (when (seq vars-sidebar-contents)
      (into [r-api-sidebar-container
             secondary-sidebar-controls] vars-sidebar-contents))
    ;; (when doc-html doc-nav)
    [r-content-container content]
    (meta-info-dialog)]])
