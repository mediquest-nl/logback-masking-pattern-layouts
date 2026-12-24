(ns nl.mediquest.logback.sentry-appender
  "Logback appender for Sentry that masks sensitive data, in the logged
  message and in the exceptions.

  Without an `encoder` in the Logback configuration the message is masked with
  the default-re->replacement patterns, and leaves out the exception. Of the
  message of an exception, which no encoder sees, only the first line is sent,
  masked with the same patterns. The lines after it can quote data, as
  PostgreSQL does with the row it refuses."
  (:gen-class
   :extends io.sentry.logback.SentryAppender
   :exposes-methods {start superStart
                     setEncoder superSetEncoder
                     setOptions superSetOptions}
   :name nl.mediquest.logback.SentryAppender
   :state state
   :init init)
  (:require
   [clojure.string :as string]
   [nl.mediquest.logback.masking-pattern-layout]
   [nl.mediquest.logback.util :refer [scrub default-re->replacement]])
  (:import
   (ch.qos.logback.core.encoder LayoutWrappingEncoder)
   (io.sentry EventProcessor Hint SentryEvent SentryOptions)
   (io.sentry.protocol SentryException)
   (nl.mediquest.logback MaskingPatternLayout)))

(def message-pattern
  "Without `%nopex` Logback adds the exception, with all of its message."
  "%.-1000msg%nopex")

(defn first-line [text]
  (first (string/split-lines text)))

(defn masked-exception-message [message]
  (some-> message first-line (scrub default-re->replacement)))

(defn mask-exceptions! [^SentryEvent event]
  (doseq [^SentryException exception (.getExceptions event)]
    (.setValue exception (masked-exception-message (.getValue exception))))
  event)

(defn exception-masker []
  (reify EventProcessor
    (^SentryEvent process [_this ^SentryEvent event ^Hint _hint]
      (mask-exceptions! event))))

(defn masking-encoder [context]
  (let [layout (doto (MaskingPatternLayout.)
                 (.setContext context)
                 (.setPattern message-pattern)
                 (.setUseDefaultMediquestReplacements true)
                 (.start))]
    (doto (LayoutWrappingEncoder.)
      (.setContext context)
      (.setLayout layout)
      (.start))))

(defn -init []
  [[] (atom #{})])

(defn configured? [this property]
  (contains? @(.state this) property))

(defn -setEncoder [this encoder]
  (swap! (.state this) conj :encoder)
  (.superSetEncoder this encoder))

(defn -setOptions [this ^SentryOptions options]
  (swap! (.state this) conj :options)
  (.addEventProcessor options (exception-masker))
  (.superSetOptions this options))

(defn -start [this]
  (when-not (configured? this :encoder)
    (.setEncoder this (masking-encoder (.getContext this))))
  (when-not (configured? this :options)
    (.setOptions this (SentryOptions.)))
  (.superStart this))
