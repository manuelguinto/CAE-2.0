#pragma once

// Provisionamiento de laboratorio. Mantener valores reales fuera del repositorio.
constexpr bool CAE2_LAB_NETWORK_ENABLED = false;
constexpr char WIFI_SSID[] = "";
constexpr char WIFI_PASSWORD[] = "";
constexpr char CAE2_LAB_API_ORIGIN[] = "https://cae2-api.test:8443";
constexpr char CAE2_LAB_NTP_HOST[] = "cae2-ntp.test";
constexpr char CAE2_LAB_ROOT_CA[] = "";
constexpr char CAE2_LAB_ESCUELA[] = "";
constexpr char CAE2_LAB_ALIAS_LECTOR[] = "";
constexpr char CAE2_LAB_DIRECCION[] = "ENTRADA";

inline bool redLaboratorioConfigurada() {
  return CAE2_LAB_NETWORK_ENABLED && WIFI_SSID[0] != 0 &&
      CAE2_LAB_ROOT_CA[0] != 0;
}
