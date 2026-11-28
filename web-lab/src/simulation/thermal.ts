import { useEffect, useState } from "react";

const WATER_HEAT_CAPACITY = 4186;
const ICE_LATENT_HEAT = 334000;

export interface ThermalState {
  volumeMl: number;
  temperatureC: number;
  iceGrams: number;
}

export function mixWater(state: ThermalState, addedMl: number, addedTempC: number): ThermalState {
  const acceptedMl = Math.min(Math.max(0, addedMl), 1000 - state.volumeMl);
  if (acceptedMl <= 0) return state;
  const currentMass = state.volumeMl / 1000;
  const addedMass = acceptedMl / 1000;
  const totalMass = currentMass + addedMass;
  const temperatureC = totalMass > 0
    ? (currentMass * state.temperatureC + addedMass * addedTempC) / totalMass
    : addedTempC;
  return { ...state, volumeMl: state.volumeMl + acceptedMl, temperatureC };
}

export function addIce(state: ThermalState, iceGrams = 45): ThermalState {
  const waterMass = state.volumeMl / 1000;
  if (waterMass <= 0) {
    return { ...state, iceGrams: state.iceGrams + iceGrams };
  }
  const energyJ = waterMass * WATER_HEAT_CAPACITY * Math.max(0, state.temperatureC);
  const energyToMeltAll = (iceGrams / 1000) * ICE_LATENT_HEAT;
  if (energyJ >= energyToMeltAll) {
    const finalMass = waterMass + iceGrams / 1000;
    const finalTemp = (energyJ - energyToMeltAll) / (finalMass * WATER_HEAT_CAPACITY);
    return {
      volumeMl: Math.min(1000, state.volumeMl + iceGrams),
      temperatureC: Math.max(0, finalTemp),
      iceGrams: state.iceGrams,
    };
  }
  const meltedGrams = (energyJ / ICE_LATENT_HEAT) * 1000;
  return {
    volumeMl: Math.min(1000, state.volumeMl + meltedGrams),
    temperatureC: 0,
    iceGrams: state.iceGrams + iceGrams - meltedGrams,
  };
}

export function heatWater(state: ThermalState, powerWatts = 180, seconds = 1): ThermalState {
  const mass = state.volumeMl / 1000;
  if (mass <= 0 || state.temperatureC >= 100) return state;
  const increase = (powerWatts * seconds) / (mass * WATER_HEAT_CAPACITY);
  return { ...state, temperatureC: Math.min(100, state.temperatureC + increase) };
}

export function useThermalSimulation() {
  const [volumeMl, setVolumeMl] = useState(400);
  const [temperatureC, setTemperatureC] = useState(22);
  const [heating, setHeating] = useState(false);
  const [sensorPlaced, setSensorPlaced] = useState(true);
  useEffect(() => {
    if (!heating) return;
    const timer = window.setInterval(() => setTemperatureC((value) => Math.min(100, value + 180 / (Math.max(0.1, volumeMl / 1000) * WATER_HEAT_CAPACITY))), 1000);
    return () => window.clearInterval(timer);
  }, [heating, volumeMl]);
  return { volumeMl, setVolumeMl, temperatureC, heating, setHeating, sensorPlaced, setSensorPlaced, beakerOnPlate: true, energyJ: (temperatureC - 22) * (volumeMl / 1000) * WATER_HEAT_CAPACITY, reset: () => { setTemperatureC(22); setHeating(false); } };
}
