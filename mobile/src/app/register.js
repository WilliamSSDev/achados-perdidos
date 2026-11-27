import { router } from 'expo-router';
import RegisterScreen from '../../screens/RegisterScreen';
export default function Register() { return <RegisterScreen onLogin={() => router.replace('/login')} />; }
