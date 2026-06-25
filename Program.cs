var builder = WebApplication.CreateBuilder(args);
var app = builder.Build();

app.MapGet("/{numero}", (string numero) =>
{
    if (!long.TryParse(numero, out long num) || num < 0)
    {
        return Results.Text("Error: Por favor proporciona un número entero positivo válido en la URL.", "text/plain", System.Text.Encoding.UTF8);
    }

    // Ejecución del algoritmo de conversión nativa
    string resultadoLetras = NumeroALetras(num);

    // Respuesta directa al navegador en texto plano
    return Results.Text($"Número solicitado: {numero}\nConvertido a letras (ES): {resultadoLetras}", "text/plain", System.Text.Encoding.UTF8);
});

app.Run();

// Algoritmo nativo en C# para conversión de números a letras en español
string NumeroALetras(long n)
{
    if (n == 0) return "cero";

    string[] unidades = { "", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve" };
    string[] decenas = { "", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa" };
    string[] centenas = { "", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos" };

    if (n < 10) return unidades[n];

    // Casos especiales entre 11 y 19
    if (n > 10 && n < 20)
    {
        return n switch
        {
            11 => "once",
            12 => "doce",
            13 => "trece",
            14 => "catorce",
            15 => "quince",
            16 => "dieciséis",
            17 => "diecisiete",
            18 => "dieciocho",
            19 => "diecinueve",
            _ => ""
        };
    }

    // Casos especiales de los veintes (21-29)
    if (n >= 20 && n < 30)
    {
        if (n == 20) return "veinte";
        return $"veintidós" switch { _ when n == 22 => "veintidós", _ when n == 23 => "veintitrés", _ when n == 26 => "veintiséis", _ => $"veinti{unidades[n % 10]}" };
    }

    // Decenas genéricas (30-99)
    if (n < 100)
    {
        long u = n % 10;
        long d = n / 10;
        return u == 0 ? decenas[d] : $"{decenas[d]} y {unidades[u]}";
    }

    // Centenas (100-999)
    if (n < 1000)
    {
        long resto = n % 100;
        long c = n / 100;
        if (c == 1 && resto > 0) return $"ciento {NumeroALetras(resto)}";
        return resto == 0 ? centenas[c] : $"{centenas[c]} {NumeroALetras(resto)}";
    }

    // Millares (1,000 - 999,999)
    if (n < 1000000)
    {
        long resto = n % 1000;
        long m = n / 1000;
        string prefijoMil = m == 1 ? "mil" : $"{NumeroALetras(m)} mil";
        return resto == 0 ? prefijoMil : $"{prefijoMil} {NumeroALetras(resto)}";
    }

    return "Número fuera de rango (Soporta hasta 999,999)";
}