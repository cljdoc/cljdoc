(ns cljdoc.render.doc-toc-test
  (:require [cljdoc.render.doc-toc :as toc]
            [cljdoc.render.rich-text :as rich-text]
            [clojure.string :as str]
            [clojure.test :as t]
            [matcher-combinators.test]))

(t/deftest extract-headings-test
  (t/is (match? [{:level 2 :text "Hello markdown" :id string?}
                 {:level 3 :text "Level 3 heading" :id string?}
                 {:level 3 :text "Bye markdown" :id string?}]
                (toc/extract-headings
                 (rich-text/render-text
                  [:cljdoc/markdown
                   (str/join "\n"
                             ["# Top level heading is skipped"
                              ""
                              "## Hello markdown"
                              ""
                              "### Level 3 heading"
                              "Some more text"
                              ""
                              "#### Skipped heading"
                              ""
                              "### Bye markdown"
                              ""])]))))
  (t/is (match? [{:level 2 :text "Hello Asciidoc" :id string?}
                 {:level 3 :text "A level 3 heading" :id string?}
                 {:level 2 :text "Bye Asciidoc" :id string?}]
                (toc/extract-headings
                 (rich-text/render-text
                  [:cljdoc/asciidoc
                   (str/join "\n"
                             ["= TITLE"
                              "Some text"
                              ""
                              "== Hello Asciidoc"
                              "Some more text"
                              ""
                              "=== A level 3 heading"
                              "Some more text"
                              ""
                              "==== Skipped heading"
                              ""
                              "== Bye Asciidoc"])])))))
