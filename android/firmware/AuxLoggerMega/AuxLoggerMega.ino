// Reference bench sketch; integrate with the existing OLED/SD/alarm firmware before deployment.
// Arduino Mega, HC-05 serial data mode 57600 8N1 via appropriate 5V/3.3V interface.
#include <Arduino.h>
#include <math.h>
const uint8_t PRESSURE_PINS[]={A0,A1}, TEMP_PINS[]={A5,A6};
const float PULLUP_OHM[]={2200.0,4600.0}; // measure actual installed resistors
const bool ENABLE_FUEL=false; // enable only after second sensor wired and calibrated
const float NTC[]={44864,25524,15067,9195,5784,3740,2480,1683,1167,824,594,434.9,323.4,244,186.6,144.5,113.3,89.9,71.9,58.1};
uint32_t seq=0,lastPressure=0,lastTemp=0;
float pressure[2]={NAN,NAN},temperature[2]={NAN,NAN};
char tx[120]; uint8_t txPos=0,txLen=0;
float adc(uint8_t pin){analogRead(pin);unsigned long sum=0;for(int i=0;i<4;i++)sum+=analogRead(pin);return sum/4.0/1023.0;}
float readPressure(uint8_t pin){float r=adc(pin);if(r<.08||r>.92)return NAN;return constrain((r-.1)*25.0,0.0,10.0);}
float readTemp(uint8_t pin,float pull){float f=adc(pin);if(f<=0||f>=1)return NAN;float r=pull*f/(1-f);for(int i=0;i<19;i++){if(r<=NTC[i]&&r>=NTC[i+1])return -40+10*i+10*(log(NTC[i])-log(r))/(log(NTC[i])-log(NTC[i+1]));}return NAN;}
void field(float v,char* out){if(isnan(v))out[0]=0;else dtostrf(v,1,3,out);}
void setup(){analogReference(DEFAULT);Serial1.begin(57600);}
void loop(){
 // Do not block on serial output. Complete a pending frame before sending another.
 while(txPos<txLen&&Serial1.availableForWrite()>0)Serial1.write(tx[txPos++]);
 uint32_t now=millis();
 if(now-lastTemp>=500||lastTemp==0){lastTemp=now;temperature[0]=readTemp(TEMP_PINS[0],PULLUP_OHM[0]);if(ENABLE_FUEL)temperature[1]=readTemp(TEMP_PINS[1],PULLUP_OHM[1]);}
 if(now-lastPressure<20)return;lastPressure=now;
 pressure[0]=readPressure(PRESSURE_PINS[0]);if(ENABLE_FUEL)pressure[1]=readPressure(PRESSURE_PINS[1]);
 uint32_t sample=seq++;if(txPos<txLen)return; // visible sequence gap, never truncate a frame
 char a[16],b[16],c[16],d[16];field(pressure[0],a);field(temperature[0],b);field(pressure[1],c);field(temperature[1],d);
 int n=snprintf(tx,sizeof(tx),"AUX1,%lu,%lu,%s,%s,%s,%s,",(unsigned long)sample,(unsigned long)now,a,b,c,d);
 if(n<0||n+6>=(int)sizeof(tx))return;uint8_t checksum=0;for(int j=0;j<n;j++)checksum^=(uint8_t)tx[j];
 int k=snprintf(tx+n,sizeof(tx)-n,"*%02X\r\n",checksum);if(k!=5)return;txLen=n+k;txPos=0;
}
