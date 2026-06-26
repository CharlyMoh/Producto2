package main

import (
	"fmt"
	"net/http"
	"strconv"
	"strings"
)

func numeroALetrasGo(n int64) string {
	if n == 0 {
		return "cero"
	}

	unidades := []string{"", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"}
	decenas := []string{"", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"}
	centenas := []string{"", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"}
	especiales := map[int64]string{
		11: "once", 12: "doce", 13: "trece", 14: "catorce", 15: "quince",
		16: "dieciséis", 17: "diecisiete", 18: "dieciocho", 19: "diecinueve",
		21: "veintiuno", 22: "veintidós", 23: "veintitrés", 24: "veinticuatro",
		25: "veinticinco", 26: "veintiséis", 27: "veintisiete", 28: "veintiocho", 29: "veintinueve",
	}

	if n < 10 {
		return unidades[n]
	}
	if val, ok := especiales[n]; ok {
		return val
	}

	if n < 100 {
		u := n % 10
		d := n / 10
		if u == 0 {
			return decenas[d]
		}
		return decenas[d] + " y " + unidades[u]
	}
	if n < 1000 {
		resto := n % 100
		c := n / 100
		if c == 1 && resto > 0 {
			return "ciento " + numeroALetrasGo(resto)
		}
		if resto == 0 {
			return centenas[c]
		}
		return centenas[c] + " " + numeroALetrasGo(resto)
	}
	if n < 1000000 {
		resto := n % 1000
		m := n / 1000
		prefijoMil := "mil"
		if m > 1 {
			prefijoMil = numeroALetrasGo(m) + " mil"
		}
		if resto == 0 {
			return prefijoMil
		}
		return prefijoMil + " " + numeroALetrasGo(resto)
	}
	return "Número fuera de rango"
}

func handlerV3(w http.ResponseWriter, r *http.Request) {
	parts := strings.Split(r.URL.Path, "/")
	numeroStr := "0"
	if len(parts) > 1 && parts[1] != "" {
		numeroStr = parts[1]
	}

	num, err := strconv.ParseInt(numeroStr, 10, 64)
	if err != nil || num < 0 {
		w.Header().Set("Content-Type", "text/plain; charset=utf-8")
		fmt.Fprint(w, "Error: Proporcione un número entero positivo válido.")
		return
	}

	w.Header().Set("Content-Type", "text/plain; charset=utf-8")
	fmt.Fprintf(w, "Número solicitado: %s\nConvertido a letras (ES): %s", numeroStr, numeroALetrasGo(num))
}

func main() {
	mux := http.NewServeMux()
	mux.HandleFunc("/", handlerV3)
	fmt.Println("Servidor Go V3 (Conversión Nativa) corriendo en http://localhost:3000/452")
	http.ListenAndServe(":3000", mux)
}
