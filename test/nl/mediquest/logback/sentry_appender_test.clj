(ns nl.mediquest.logback.sentry-appender-test
  (:require
   [clojure.string :as string]
   [clojure.test :refer [deftest is testing]]
   [nl.mediquest.logback.sentry-appender :as sut])
  (:import
   (ch.qos.logback.classic Level Logger LoggerContext)
   (ch.qos.logback.classic.joran JoranConfigurator)
   (io.sentry Sentry SentryEvent SentryOptions SentryOptions$BeforeSendCallback)
   (io.sentry.protocol SentryException)
   (java.io ByteArrayInputStream)
   (nl.mediquest.logback SentryAppender)
   (org.slf4j LoggerFactory)))

(def refused-row
  (str "ERROR: new row violates check constraint for foo@bar.baz\n"
       "  Detail: Failing row contains (1, Mevrouw Jansen)."))

(defn options
  "Options that keep each event in `events` in place of sending it."
  [events]
  (doto (SentryOptions.)
    (.setDsn "http://key@localhost/1")
    (.setBeforeSend (reify SentryOptions$BeforeSendCallback
                      (execute [_this event _hint]
                        (swap! events conj event)
                        nil)))))

(defn logged-event
  "The event for Sentry of an error with `message` and `exception`."
  [message exception]
  (let [events (atom [])
        context (LoggerFactory/getILoggerFactory)
        appender (doto (SentryAppender.)
                   (.setContext context)
                   (.setOptions (options events))
                   (.start))
        ^Logger logger (doto (.getLogger context "sentry-appender-test")
                         (.setAdditive false)
                         (.addAppender appender))]
    (try
      (.error logger ^String message ^Throwable exception)
      (first @events)
      (finally
        (.detachAndStopAllAppenders logger)
        (Sentry/close)))))

(defn exception-messages [^SentryEvent event]
  (map #(.getValue ^SentryException %) (.getExceptions event)))

(defn formatted-message [^SentryEvent event]
  (string/trim (.getFormatted (.getMessage event))))

(deftest sentry-appender-test
  (testing "should mask the message, and leave the exception out of it"
    (is (= "not stored, email:*****"
           (formatted-message (logged-event "not stored, email:\"my-email.nl\""
                                            (ex-info refused-row {}))))))

  (testing "should send the first line of each exception, masked"
    (is (= ["ERROR: new row violates check constraint for <email>" "not stored"]
           (exception-messages
            (logged-event "failed" (ex-info "not stored" {} (ex-info refused-row {})))))))

  (testing "should take an exception without a message, and none at all"
    (is (= [nil] (exception-messages (logged-event "failed" (Exception.)))))
    (is (empty? (exception-messages (logged-event "failed" nil))))))

(def configuration
  "<configuration>
     <appender name=\"SENTRY\" class=\"nl.mediquest.logback.SentryAppender\">
       <minimumEventLevel>WARN</minimumEventLevel>
     </appender>
     <root level=\"INFO\"><appender-ref ref=\"SENTRY\"/></root>
   </configuration>")

(deftest configuration-test
  (testing "should start from a configuration without an encoder or options"
    (let [context (LoggerContext.)]
      (.doConfigure (doto (JoranConfigurator.)
                      (.setContext context))
                    (ByteArrayInputStream. (.getBytes configuration)))
      (let [appender (.getAppender (.getLogger context "ROOT") "SENTRY")]
        (is (instance? SentryAppender appender))
        (is (.isStarted appender))
        (is (sut/configured? appender :encoder))
        (is (sut/configured? appender :options))
        (is (= Level/WARN (.getMinimumEventLevel appender))))
      (.stop context))))
