(ns cljdoc.render.doc-toc-test
  (:require [cljdoc.render.doc-toc :as toc]
            [cljdoc.render.rich-text :as rich-text]
            [clojure.string :as str]
            [clojure.test :as t]
            [matcher-combinators.test]))

(t/deftest extract-headings-test
  ;; Markdown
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
                              ""])])))
        "Extracts only level 2/3 headings")
  (t/is (match? [{:level 2 :text "Markdown with link" :id string?}
                 {:level 2 :text "Markdown with partial link" :id string?}
                 {:level 2 :text "Foo code" :id string?}]
                (toc/extract-headings
                 (rich-text/render-text
                  [:cljdoc/markdown
                   (str/join "\n"
                             ["## [Markdown with link](doc/install.md)"
                              ""
                              "## Markdown with [partial](bar.md) link"
                              ""
                              "## Foo `code`"
                              ""])])))
        "Handles markups inside headings")

  ;; AsciiDoc
  (t/is (match? [{:level 2 :text "Hello AsciiDoc" :id string?}
                 {:level 3 :text "A level 3 heading" :id string?}
                 {:level 2 :text "Bye AsciiDoc" :id string?}]
                (toc/extract-headings
                 (rich-text/render-text
                  [:cljdoc/asciidoc
                   (str/join "\n"
                             ["= TITLE"
                              "Some text"
                              ""
                              "== Hello AsciiDoc"
                              "Some more text"
                              ""
                              "=== A level 3 heading"
                              "Some more text"
                              ""
                              "==== Skipped heading"
                              ""
                              "== Bye AsciiDoc"])]))))

  (t/is (match? [{:level 2 :text "Foo bar" :id string?}
                 {:level 2 :text "Foo code" :id string?}
                 {:level 2 :text "My heading" :id string?}]
                (toc/extract-headings
                 (rich-text/render-text
                  [:cljdoc/asciidoc
                   (str/join "\n"
                             ["== Foo link:baz.md[bar]"
                              ""
                              "== Foo `code`"
                              ""
                              "== [[cust-id]]My heading"])])))))
