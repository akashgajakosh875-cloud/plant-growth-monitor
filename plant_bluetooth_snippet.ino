// ADD this to your existing plant monitor sketch.
// HC-05 wiring: HC-05 TX -> D2, HC-05 RX -> D3 through a divider (1k from D3, 2k to GND), VCC -> 5V, GND -> GND.
// These pins do not clash with your D6, D11, D12, D13 and the I2C LCD.
#include <SoftwareSerial.h>
SoftwareSerial bt(2, 3);   // RX, TX

void setup() {
  // ...your existing setup()...
  bt.begin(9600);          // HC-05 default speed
}

// Call this at the end of your loop(), once per second.
// Replace the variables with the ones already in your sketch:
//   temp (C), hum (%), soilPct (0-100, 100 = wet), lightPct (0-100), heightCm, pumpOn (true/false)
void sendToApp(float temp, float hum, int soilPct, int lightPct, float heightCm, bool pumpOn) {
  bt.print("T:");  bt.print(temp, 0);
  bt.print(",H:"); bt.print(hum, 0);
  bt.print(",S:"); bt.print(soilPct);
  bt.print(",L:"); bt.print(lightPct);
  bt.print(",D:"); bt.print(heightCm, 1);
  bt.print(",P:"); bt.println(pumpOn ? 1 : 0);   // println ends the line with a newline
}
// Example line sent: T:28,H:65,S:55,L:70,D:12.5,P:0
// Soil %: soilPct = map(rawSoil, DRY_VALUE, WET_VALUE, 0, 100); soilPct = constrain(soilPct, 0, 100);
