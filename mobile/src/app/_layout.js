import { Stack } from 'expo-router';
import { SafeAreaProvider } from 'react-native-safe-area-context';
import { KeyboardProvider } from 'react-native-keyboard-controller';
import { AppProvider } from '../../context/AppContext';
export default function Layout() {
  return <SafeAreaProvider><KeyboardProvider preload={false}><AppProvider><Stack screenOptions={{ headerShown: false }} /></AppProvider></KeyboardProvider></SafeAreaProvider>;
}
