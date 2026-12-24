(ns nl.mediquest.logback.util
  (:require
   [clojure.string :as string]))

;; Regexes used with string/replace, applied from top to bottom
(def default-re->replacement
  (array-map
   ;; Common patterns
   #"(?:(?<![a-z0-9!#$%&'*+/=?^_`{|}~-])[a-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\.[a-z0-9!#$%&'*+/=?^_`{|}~-]+)*|\"(?:[\x01-\x08\x0b\x0c\x0e-\x1f\x21\x23-\x5b\x5d-\x7f]|\\[\x01-\x09\x0b\x0c\x0e-\x7f])*\")@(?:(?:[a-z0-9](?:[a-z0-9-]*[a-z0-9])?\.)+[a-z0-9](?:[a-z0-9-]*[a-z0-9])?|\[(?:(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?)\.){3}(?:25[0-5]|2[0-4][0-9]|[01]?[0-9][0-9]?|[a-z0-9-]*[a-z0-9]:(?:[\x01-\x08\x0b\x0c\x0e-\x1f\x21-\x5a\x53-\x7f]|\\[\x01-\x09\x0b\x0c\x0e-\x7f])+)\])" "<email>"
   #"(?:\+31[\s-]?|0031[\s-]?|0)6[\s-]?[1-9]\d{7}" "<telefoon>"
   #"(?i)NL\s?\d{2}\s?[A-Z]{0,4}\s?\d{4}\s?\d{0,2}" "<iban>"
   #"\b(?:4[0-9]{3}[ -]?[0-9]{4}[ -]?[0-9]{4}[ -]?[0-9]{4}|5[1-5][0-9]{2}[ -]?[0-9]{4}[ -]?[0-9]{4}[ -]?[0-9]{4}|3[47][0-9]{2}[ -]?[0-9]{6}[ -]?[0-9]{5})\b" "<creditcard>"
   ;; Found in code
   #"(?i)(bsn(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(bsn(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(password(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(password(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(pw(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(pw(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(agb(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(agb(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(name(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(name(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(naam(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(naam(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(email(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(email(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(?i)(e-mail(?:=\s*|\:\s*|\s*|=\s*))\w+" "$1*****"
   #"(?i)(e-mail(?:=\s*|\:\s*|\s*|=\s*))\".*\"" "$1*****"
   #"(postgresql:\/\/.*:)[\s\S]*@" "$1*****@"))

(defn re-replacement-pairs
  "The regexes with their replacements to apply for the `state` of a layout,
  in order: the custom ones, then the default ones when it uses those. As
  pairs, since a map of this size does not keep its order."
  [{:keys [regexes replacements use-default-replacements?] :as _state}]
  (concat (map vector regexes replacements)
          (when use-default-replacements?
            default-re->replacement)))

(defn scrub [message re-replacement-pairs]
  (reduce (fn [text [regex replacement]]
            (string/replace text regex replacement))
          message
          re-replacement-pairs))
