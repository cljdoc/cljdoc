(ns cljdoc.client.mobile
  "Support for mobile/small screens"
  (:require ["preact" :refer [h render]]
            ["preact/hooks" :refer [useState useEffect]]
            [cljdoc.client.dom :as dom]
            [cljdoc.client.page :as page]
            [cljdoc.client.secondary-sidebar :as secondary-sidebar]))

(defn list-icon []
  #jsx [:svg {:xmlns "http://www.w3.org/2000/svg"
              :class "w1 h1 mr2"
              :viewBox "0 0 24 24"
              :fill "currentColor"}
        [:circle {:cx "5" :cy "6" :r "1.5"}]
        [:circle {:cx "5" :cy "12" :r "1.5"}]
        [:circle {:cx "5" :cy "18" :r "1.5"}]
        [:rect {:x "9" :y "5" :width "12" :height "2" :rx "1"}]
        [:rect {:x "9" :y "11" :width "12" :height "2" :rx "1"}]
        [:rect {:x "9" :y "17" :width "12" :height "2" :rx "1"}]])

(defn toc-icon []
  #jsx [:svg {:xmlns "http://www.w3.org/2000/svg"
              :class "w1 h1 mr2"
              :viewBox "0 0 24 24"
              :fill "currentColor"}
        [:rect {:x "4" :y "5" :width "16" :height "2" :rx "1"}]
        [:rect {:x "4" :y "11" :width "12" :height "2" :rx "1"}]
        [:rect {:x "4" :y "17" :width "14" :height "2" :rx "1"}]])

(defn left-chevron-icon []
  #jsx [:svg {:xmlns "http://www.w3.org/2000/svg"
              :class "w1 h1 mr2"
              :viewBox "0 0 32 32"}
        [:path {:d "M20 1 L24 5 L14 16 L24 27 L20 31 L6 16 z"}]])

(defn- secondary-nav-label []
  (if (page/is-article) "On This Page" "Definitions"))

(defn MobileNav []
  (let [[scroll-pos-main set-scroll-pos-main] (useState nil)
        [scroll-pos-nav set-scroll-pos-nav] (useState nil)
        ;; nil: menu closed, :main/:secondary: which sidebar is shown
        [menu-state set-menu-state] (useState nil)
        secondary-view (dom/query ".js--namespace-contents-scroll-view")
        secondary-avail? (and secondary-view
                              (not (:hidden (secondary-sidebar/read-user-preference))))
        main-view (dom/query ".js--main-scroll-view")
        main-sidebar (dom/query ".js--main-sidebar")
        sidebar-for (fn [which]
                      (if (= :secondary which) secondary-view main-sidebar))
        close-nav (fn []
                    (let [scroll-pos (.-scrollY js/window)]
                      (dom/remove-class main-view "dn")
                      (when main-sidebar
                        (dom/replace-class main-sidebar "db" "dn"))
                      (when secondary-view
                        (dom/replace-class secondary-view "db" "dn"))
                      (.scrollTo js/window 0 scroll-pos-main)
                      (set-menu-state nil)
                      (set-scroll-pos-nav scroll-pos)))
        open-nav (fn [which]
                   (let [scroll-pos (.-scrollY js/window)
                         sidebar (sidebar-for which)
                         other-sidebar (sidebar-for (if (= :secondary which) :main :secondary))]
                     (when main-view (dom/add-class main-view "dn"))
                     (when sidebar
                       (dom/add-class sidebar "flex-grow-1")
                       (dom/replace-class sidebar "dn" "db"))
                     (when other-sidebar
                       (dom/replace-class other-sidebar "db" "dn"))
                     (.scrollTo js/window 0 scroll-pos-nav)
                     (set-menu-state which)
                     (set-scroll-pos-main scroll-pos)))
        ;; One row of menu targets. A target's button doubles as the
        ;; Back to Content close affordance while its own menu is open
        ;; the other target's button switches menus.
        nav-button (fn [{:keys [which label icon]}]
                     (let [open? (= menu-state which)
                           width (if secondary-avail? "w-50" "w-100")]
                       #jsx [:<>
                             [:button {:class (str "outline-0 bw0 bg-transparent " width " tl pa2 flex items-center")
                                       :onClick (if open? close-nav (fn [] (open-nav which)))}
                              (if open? (left-chevron-icon) icon)
                              [:span {:class "dib"}
                               (if open? "Back to Content" label)]]]))]
    ;; While the menu is open, a tap on an in-page anchor of the secondary
    ;; sidebar (TOC / definitions links) closes the menu first so that the
    ;; content is visible again for the anchor jump.
    (useEffect (fn []
                 (when (and secondary-view menu-state)
                   (let [handler (fn [e]
                                   (when (.closest (.-target e) "a")
                                     (close-nav)))
                         cleanup (fn []
                                   (.removeEventListener secondary-view "click" handler))]
                     (.addEventListener secondary-view "click" handler)
                     cleanup)))
               [menu-state])
    #jsx [:<>
          [:div {:class "bg-light-gray"}
           [:div {:class "flex"}
            (nav-button {:which :main
                         :label "Articles & Namespaces"
                         :icon (list-icon)})
            (when secondary-avail?
              (nav-button {:which :secondary
                           :label (secondary-nav-label)
                           :icon (toc-icon)}))]]]))

(defn init []
  (when (page/is-project-doc)
    (when-let [mobile-nav-node (dom/query "#cljdoc-js--mobile-nav")]
      (render (h MobileNav) mobile-nav-node))))
