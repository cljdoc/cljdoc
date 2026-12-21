(ns cljdoc.client.secondary-sidebar
  "Visitor-side behaviour for the secondary (vars / On This Page) sidebar
  placement controls.

  The controls and the top bar restore button are server-rendered, see
  cljdoc.render.layout; this namespace wires their behaviour: clicks are
  bound, the active placement is reflected via the controls' data-placement
  attribute (styled in cljdoc.css) and the restore button is shown only
  while the sidebar is hidden. The choice is persisted in localStorage and
  applied via flexbox order / display.

  All controls are shown on desktop screens only (dn + flex/dib-ns): the
  mobile layout offers the sidebar through the nav menu instead."
  (:require [cljdoc.client.dom :as dom]))

(def ^:private storage-key "secondary_sidebar")
(def ^:private placements #{"left" "right"})

(defn read-user-preference
  "Return {:placement \"left\"|\"right\", :hidden bool}, with defaults for
  missing or corrupt storage values."
  []
  (let [stored (try (.parse js/JSON (or (.getItem js/localStorage storage-key) "null"))
                    (catch :default _ nil))
        placement (when stored (:placement stored))]
    {:placement (if (contains? placements placement) placement "left")
     :hidden    (boolean (when stored (:hidden stored)))}))

(defn write-user-preference!
  [{:keys [placement hidden]}]
  (.setItem js/localStorage storage-key
            (.stringify js/JSON {:placement placement :hidden hidden})))

(defn- apply!
  "Position the secondary sidebar via flexbox order, the main sidebar is
  always leftmost. Hidden is applied via inline display (an empty string
  falls back to the responsive classes of the container)."
  [{:keys [placement hidden]}]
  (when-let [secondary (dom/query ".js--namespace-contents-scroll-view")]
    (let [main (dom/query ".js--main-sidebar")
          content (dom/query ".js--main-scroll-view")
          secondary-right? (= "right" placement)]
      (when main (set! (.-order (.-style main)) "1"))
      (set! (.-order (.-style secondary)) (if secondary-right? "3" "2"))
      (when content (set! (.-order (.-style content)) (if secondary-right? "2" "3")))
      (set! (.-display (.-style secondary)) (if hidden "none" "")))))

(defn- update-controls!
  "Reflect `placement` in the server-rendered controls; the active button is
  highlighted via cljdoc.css on the data-placement attribute."
  [placement]
  (when-let [controls (dom/query "#cljdoc-js--secondary-sidebar-controls")]
    (.setAttribute controls "data-placement" placement)))

(defn- update-restore-button!
  "The restore button is server-rendered hidden; clear the inline display
  only while the sidebar is hidden. Its dn dib-ns classes keep it off small
  screens either way."
  [hidden]
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-restore")]
    (set! (.-display (.-style btn)) (if hidden "" "none"))))

(defn- refresh-ui!
  [{:keys [placement hidden]}]
  (update-controls! placement)
  (update-restore-button! hidden))

(defn- select!
  "Persist `pref`, apply it and refresh the controls accordingly."
  [pref]
  (write-user-preference! pref)
  (apply! pref)
  (refresh-ui! pref))

(defn- wire-controls!
  "Bind clicks of the server-rendered placement controls to `select!`."
  [select-fn]
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-pin-left")]
    (.addEventListener btn "click"
                       (fn [] (select-fn {:placement "left", :hidden false}))))
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-pin-right")]
    (.addEventListener btn "click"
                       (fn [] (select-fn {:placement "right", :hidden false}))))
  (when-let [hide-btn (dom/query "#cljdoc-js--secondary-sidebar-hide")]
    (.addEventListener hide-btn "click"
                       (fn [] (select-fn (assoc (read-user-preference) :hidden true)))))
  (when-let [restore-btn (dom/query "#cljdoc-js--secondary-sidebar-restore")]
    (.addEventListener restore-btn "click"
                       (fn [] (select-fn (assoc (read-user-preference) :hidden false))))))

(defn init []
  (when (dom/query ".js--namespace-contents-scroll-view")
    (let [pref (read-user-preference)]
      (wire-controls! select!)
      (apply! pref)
      (refresh-ui! pref))))
