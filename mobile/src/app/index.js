import { Redirect } from 'expo-router';
import { useApp } from '../../context/AppContext';
export default function Index() { const { session } = useApp(); return <Redirect href={session ? '/lookup' : '/register'} />; }
