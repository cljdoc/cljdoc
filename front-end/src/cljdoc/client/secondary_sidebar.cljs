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
(def ^:private valid-placements #{"left" "right"})

(defn read-user-preference
  "Return {:placement \"left\"|\"right\", :hidden bool}, with defaults for
  missing or corrupt storage values."
  []
  (let [stored (try (.parse js/JSON (or (.getItem js/localStorage storage-key) "null"))
                    (catch :default _ nil))
        placement (when stored (:placement stored))]
    {:placement (if (contains? valid-placements placement) placement "left")
     :hidden    (boolean (when stored (:hidden stored)))}))

(defn write-user-preference!
  [{:keys [placement hidden]}]
  (.setItem js/localStorage storage-key
            (.stringify js/JSON {:placement placement :hidden hidden})))

(defn- apply-user-preference!
  [{:keys [placement hidden]}]

  ;; Directly order the sidebars and main content via setting flexbox "order"
  (when-let [secondary (dom/query ".js--namespace-contents-scroll-view")]
    (let [main (dom/query ".js--main-sidebar")
          content (dom/query ".js--main-scroll-view")
          secondary-right? (= "right" placement)]
      (when main (set! (.-order (.-style main)) "1"))
      (set! (.-order (.-style secondary)) (if secondary-right? "3" "2"))
      (when content (set! (.-order (.-style content)) (if secondary-right? "2" "3")))
      (set! (.-display (.-style secondary)) (if hidden "none" ""))))

  ;; Set data-placement so that css highlights currently active control icon
  (when-let [controls (dom/query "#cljdoc-js--secondary-sidebar-controls")]
    (.setAttribute controls "data-placement" placement))

  ;; Show/Hide the restore button on the top bar
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-restore")]
    (set! (.-display (.-style btn)) (if-not hidden "" "none"))))

(defn- update-preference!
  "Persist `preference` and apply it."
  [preference]
  (write-user-preference! preference)
  (apply-user-preference! preference))

(defn- bind-control-clicks!
  "Bind clicks of the server-rendered placement controls to
  `select-preference-fn`."
  []
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-pin-left")]
    (.addEventListener btn "click"
                       (fn [] (update-preference! {:placement "left", :hidden false}))))
  (when-let [btn (dom/query "#cljdoc-js--secondary-sidebar-pin-right")]
    (.addEventListener btn "click"
                       (fn [] (update-preference! {:placement "right", :hidden false}))))
  (when-let [hide-btn (dom/query "#cljdoc-js--secondary-sidebar-hide")]
    (.addEventListener hide-btn "click"
                       (fn [] (update-preference! (assoc (read-user-preference) :hidden true)))))
  (when-let [restore-btn (dom/query "#cljdoc-js--secondary-sidebar-restore")]
    (.addEventListener restore-btn "click"
                       (fn [] (update-preference! (assoc (read-user-preference) :hidden false))))))

(defn init []
  (when (dom/query ".js--namespace-contents-scroll-view")
      (bind-control-clicks!)
      (apply-user-preference! (read-user-preference))))
