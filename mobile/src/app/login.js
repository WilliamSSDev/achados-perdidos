import { router } from 'expo-router';
import LoginScreen from '../../screens/LoginScreen';
import { useApp } from '../../context/AppContext';
export default function Login() {
  const { setSession } = useApp();
  return <LoginScreen onCreateAccount={() => router.replace('/register')} onLoginSuccess={(data) => { setSession(data); router.replace('/lookup'); }} />;
}
