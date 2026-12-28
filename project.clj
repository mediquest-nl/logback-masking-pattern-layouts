(defproject nl.mediquest/logback.masking-pattern-layouts "2.1.0"
  :description "Logback appenders for scrubbing sensitive data from logs"
  :url "https://github.com/mediquest-nl/logback-masking-pattern-layouts"
  :license {:name "The MIT License"}
  :aot [nl.mediquest.logback.masking-pattern-layout
        nl.mediquest.logback.google-cloud-masking-pattern-layout
        nl.mediquest.logback.sentry-appender]
  :dependencies [[org.clojure/clojure "1.12.8"]
                 [cheshire "6.2.1"]
                 [ch.qos.logback/logback-classic "1.2.13" :exclusions [org.slf4j/slf4j-api]]
                 [io.sentry/sentry-logback "8.69.1" :scope "provided"]
                 [org.slf4j/slf4j-api "1.7.36" :scope "provided"]]
  :profiles {:dev {:dependencies [[org.clojure/clojure "1.12.8"]]}}
  :test-selectors {:unit (complement :integration)
                   :integration :integration})
