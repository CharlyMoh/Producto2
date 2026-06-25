using System.Text.Json;
using System.Text.RegularExpressions;
using System.Web;

var builder = WebApplication.CreateBuilder(args);
var app = builder.Build();

app.MapGet("/{numero}", async (string numero) =>
{
    // Estructuración del SOAP Envelope
    var soapEnvelope = $@"<?xml version=""1.0"" encoding=""utf-8""?>
<soap:Envelope xmlns:soap=""http://schemas.xmlsoap.org/soap/envelope/"">
  <soap:Body>
    <NumberToWords xmlns=""http://www.dataaccess.com/webservicesserver/"">
      <ubiNum>{numero}</ubiNum>
    </NumberToWords>
  </soap:Body>
</soap:Envelope>";

    using var client = new HttpClient();

    // Configuración explícita de la petición HTTP POST para evitar bloqueos del servidor remoto
    var requestSoap = new HttpRequestMessage(HttpMethod.Post, "https://www.dataaccess.com/webservicesserver/NumberConversion.wso");
    requestSoap.Content = new StringContent(soapEnvelope, System.Text.Encoding.UTF8, "text/xml");
    requestSoap.Headers.Add("User-Agent", "Mozilla/5.0 (.NET 10 Web Application)");

    try
    {
        // 1. EJECUCIÓN Y PARSEO DEL SERVICIO SOAP
        var responseSoap = await client.SendAsync(requestSoap);
        var xml = await responseSoap.Content.ReadAsStringAsync();

        var match = Regex.Match(xml, @"<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>");
        var resultadoIngles = match.Success ? match.Groups[1].Value.Trim() : null;

        if (string.IsNullOrEmpty(resultadoIngles))
        {
            return Results.Text("Error: No se pudo mapear la respuesta del servicio SOAP remoto.", "text/plain", System.Text.Encoding.UTF8);
        }

        // 2. TRADUCCIÓN MEDIANTE API PÚBLICA (Mapeo nativo con System.Text.Json)
        var urlTraductor = $"https://api.mymemory.translated.net/get?q={HttpUtility.UrlEncode(resultadoIngles)}&langpair=en|es";

        var requestTranslation = new HttpRequestMessage(HttpMethod.Get, urlTraductor);
        requestTranslation.Headers.Add("User-Agent", "Mozilla/5.0 (.NET 10 Web Application)");

        var responseTranslation = await client.SendAsync(requestTranslation);
        var jsonResponse = await responseTranslation.Content.ReadAsStringAsync();

        // Parseo dinámico del JSON sin necesidad de declarar clases/modelos pesados
        using var jsonDoc = JsonDocument.Parse(jsonResponse);
        var resultadoEspanol = jsonDoc.RootElement
            .GetProperty("responseData")
            .GetProperty("translatedText")
            .GetString()?.ToLower() ?? "error en la traducción";

        // Respuesta final estructurada en texto plano al navegador
        return Results.Text($"Número solicitado: {numero}\nResultado SOAP (EN): {resultadoIngles}\nResultado Traducido (ES): {resultadoEspanol}", "text/plain", System.Text.Encoding.UTF8);
    }
    catch (Exception ex)
    {
        return Results.Text($"Error en el pipeline de infraestructura: {ex.Message}", "text/plain");
    }
});

app.Run();