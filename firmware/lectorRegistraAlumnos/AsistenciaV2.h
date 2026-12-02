#pragma once

#include <Arduino.h>
#include <ArduinoJson.h>
#include <HTTPClient.h>
#include <WiFiClientSecure.h>
#include <esp_random.h>
#include <mbedtls/sha256.h>

#include "config.h"

namespace asistenciaV2 {

constexpr size_t MAX_TOKEN = 2048;
inline char credencial[MAX_TOKEN + 1] = {};

inline bool caracterSegmento(char c) {
  return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z') ||
      (c >= '0' && c <= '9') || c == '-' || c == '_';
}

inline bool jwtBienFormado(const char* valor, size_t largo) {
  if (largo < 3 || largo > MAX_TOKEN || valor[0] == '.' || valor[largo - 1] == '.') {
    return false;
  }
  size_t puntos = 0;
  for (size_t i = 0; i < largo; ++i) {
    if (valor[i] == '.') {
      if (valor[i - 1] == '.') return false;
      ++puntos;
    } else if (!caracterSegmento(valor[i])) {
      return false;
    }
  }
  return puntos == 2;
}

inline void borrarCredencial() {
  memset(credencial, 0, sizeof(credencial));
}

inline void recibirCredencial() {
  if (!CAE2_LAB_NETWORK_ENABLED) return;

  constexpr char prefijo[] = "CAE2 TOKEN ";
  static char linea[MAX_TOKEN + sizeof(prefijo)] = {};
  static size_t usados = 0;
  static bool invalida = false;
  for (int i = 0; i < 192 && Serial.available(); ++i) {
    char car = static_cast<char>(Serial.read());
    if (car == '\r') continue;
    if (car != '\n') {
      if (car == '\0' || usados + 1 >= sizeof(linea)) {
        invalida = true;
      } else if (!invalida) {
        linea[usados++] = car;
      }
      continue;
    }

    if (!invalida && strcmp(linea, "CAE2 LIMPIAR") == 0) {
      borrarCredencial();
      Serial.println("Credencial temporal eliminada");
    } else if (!invalida && strncmp(linea, prefijo, sizeof(prefijo) - 1) == 0) {
      const char* token = linea + sizeof(prefijo) - 1;
      size_t largo = strlen(token);
      if (jwtBienFormado(token, largo)) {
        borrarCredencial();
        memcpy(credencial, token, largo);
        Serial.println("Credencial temporal cargada");
      } else {
        Serial.println("Formato de credencial invalido");
      }
    }
    memset(linea, 0, sizeof(linea));
    usados = 0;
    invalida = false;
  }
}

inline bool segmentoValido(const char* valor) {
  size_t largo = strlen(valor);
  if (largo == 0 || largo > 128) return false;
  for (size_t i = 0; i < largo; ++i) {
    if (!caracterSegmento(valor[i])) return false;
  }
  return true;
}

inline bool origenValido() {
  constexpr char esquema[] = "https://";
  if (strncmp(CAE2_LAB_API_ORIGIN, esquema, sizeof(esquema) - 1) != 0) return false;
  const char* host = CAE2_LAB_API_ORIGIN + sizeof(esquema) - 1;
  return host[0] != '\0' && strpbrk(host, "/\\?#@ \r\n\t") == nullptr;
}

inline bool provisionCompleta() {
  return redLaboratorioConfigurada() && origenValido() &&
      segmentoValido(CAE2_LAB_ESCUELA) && strlen(CAE2_LAB_ALIAS_LECTOR) >= 32 &&
      segmentoValido(CAE2_LAB_ALIAS_LECTOR) &&
      (strcmp(CAE2_LAB_DIRECCION, "ENTRADA") == 0 || strcmp(CAE2_LAB_DIRECCION, "SALIDA") == 0);
}

inline String hexadecimal(const uint8_t* bytes, size_t cantidad) {
  constexpr char digitos[] = "0123456789abcdef";
  String resultado;
  resultado.reserve(cantidad * 2);
  for (size_t i = 0; i < cantidad; ++i) {
    resultado += digitos[bytes[i] >> 4];
    resultado += digitos[bytes[i] & 0x0f];
  }
  return resultado;
}

inline String referenciaLector(uint16_t ranura) {
  String origen = String(CAE2_LAB_ESCUELA) + "|" + CAE2_LAB_ALIAS_LECTOR + "|" + String(ranura);
  uint8_t digest[32];
  if (mbedtls_sha256(reinterpret_cast<const unsigned char*>(origen.c_str()), origen.length(), digest, 0) != 0) {
    return "";
  }
  return hexadecimal(digest, sizeof(digest));
}

inline String cuerpoEvento(uint16_t ranura, const char* instante) {
  String referencia = referenciaLector(ranura);
  if (referencia.length() != 64) return "";

  uint8_t nonce[16];
  esp_fill_random(nonce, sizeof(nonce));
  JsonDocument evento;
  evento["eventoId"] = hexadecimal(nonce, sizeof(nonce));
  evento["referenciaLector"] = referencia;
  evento["instante"] = instante;
  evento["direccion"] = CAE2_LAB_DIRECCION;
  String cuerpo;
  serializeJson(evento, cuerpo);
  return cuerpo;
}

struct Resultado {
  int estado;
  bool confirmado;
};

inline Resultado enviar(const String& url, const String& cuerpo) {
  WiFiClientSecure cliente;
  cliente.setCACert(CAE2_LAB_ROOT_CA);
  cliente.setHandshakeTimeout(8);
  HTTPClient http;
  http.setConnectTimeout(8000);
  http.setTimeout(8000);
  http.setFollowRedirects(HTTPC_DISABLE_FOLLOW_REDIRECTS);
  if (!http.begin(cliente, url)) return {-1, false};

  http.addHeader("Content-Type", "application/json");
  http.addHeader("Accept", "application/json");
  http.addHeader("Authorization", String("Bearer ") + credencial);
  int estado = http.POST(cuerpo);
  bool confirmado = false;
  if (estado == 200) {
    JsonDocument datos;
    if (!deserializeJson(datos, http.getString())) {
      const char* registroId = datos["registroId"] | "";
      confirmado = registroId[0] != '\0';
    }
  }
  http.end();
  return {estado, confirmado};
}

inline Resultado registrar(const String& cuerpo) {
  String url = String(CAE2_LAB_API_ORIGIN) + "/api/v2/escuelas/" +
      CAE2_LAB_ESCUELA + "/asistencia/eventos";
  Resultado resultado = enviar(url, cuerpo);
  int estado = resultado.estado;
  if (estado <= 0 || estado == 502 || estado == 503 || estado == 504) {
    // Conservar el mismo evento si se guardó sin confirmación.
    return enviar(url, cuerpo);
  }
  return resultado;
}

} // namespace asistenciaV2
