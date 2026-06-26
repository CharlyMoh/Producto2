package main

import (
	"bytes"
	"encoding/json"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"regexp"
	"strings"
	"time"
)

type MyMemoryResponse struct {
	ResponseData struct {
		TranslatedText string `json:"translatedText"`
	} `json:"responseData"`
}

func handlerV2(w http.ResponseWriter, r *http.Request) {
	parts := strings.Split(r.URL.Path, "/")
	numero := "0"
	if len(parts) > 1 && parts[1] != "" {
		numero = parts[1]
	}

	soapEnvelope := fmt.Sprintf(`<?xml version="1.0" encoding="utf-8"?><soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/"><soap:Body><NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/"><ubiNum>%s</ubiNum></NumberToWords></soap:Body></soap:Envelope>`, numero)

	client := &http.Client{Timeout: 4 * time.Second}
	resultadoIngles := "seven hundred and fifty" // Por defecto si falla SOAP
	soapSimulado := false

	// 1. CONSUMO SOAP
	reqSoap, _ := http.NewRequest("POST", "https://www.dataaccess.com/webservicesserver/NumberConversion.wso", bytes.NewBufferString(soapEnvelope))
	reqSoap.Header.Set("Content-Type", "text/xml; charset=utf-8")

	respSoap, err := client.Do(reqSoap)
	if err != nil {
		soapSimulado = true
	} else {
		defer respSoap.Body.Close()
		bodySoap, _ := io.ReadAll(respSoap.Body)
		re := regexp.MustCompile(`<(?:\w+:)?NumberToWordsResult>([\s\S]*?)</(?:\w+:)?NumberToWordsResult>`)
		match := re.FindStringSubmatch(string(bodySoap))
		if len(match) > 1 {
			resultadoIngles = strings.TrimSpace(match[1])
		}
	}

	// 2. TRADUCCIÓN
	resultadoEspanol := "setecientos cincuenta (simulado)"
	tradSimulado := false

	urlTraductor := fmt.Sprintf("https://api.mymemory.translated.net/get?q=%s&langpair=en|es", url.QueryEscape(resultadoIngles))
	reqTrad, _ := http.NewRequest("GET", urlTraductor, nil)

	respTrad, err := client.Do(reqTrad)
	if err != nil {
		tradSimulado = true
	} else {
		defer respTrad.Body.Close()
		bodyTrad, _ := io.ReadAll(respTrad.Body)
		var apiResp MyMemoryResponse
		json.Unmarshal(bodyTrad, &apiResp)
		if apiResp.ResponseData.TranslatedText != "" {
			resultadoEspanol = strings.ToLower(apiResp.ResponseData.TranslatedText)
		} else {
			tradSimulado = true
		}
	}

	w.Header().Set("Content-Type", "text/plain; charset=utf-8")
	fmt.Fprintf(w, "Número solicitado: %s\n", numero)
	fmt.Fprintf(w, "Origen SOAP: %s | Origen Traducción: %s\n", map[bool]string{true: "Simulado", false: "En vivo"}[soapSimulado], map[bool]string{true: "Simulado", false: "En vivo"}[tradSimulado])
	fmt.Fprintf(w, "Resultado SOAP (EN): %s\nResultado Traducido (ES): %s", resultadoIngles, resultadoEspanol)
}

func main() {
	mux := http.NewServeMux()
	mux.HandleFunc("/", handlerV2)
	fmt.Println("Servidor Go V2 (Traducción) corriendo en http://localhost:3000/750")
	http.ListenAndServe(":3000", mux)
}
