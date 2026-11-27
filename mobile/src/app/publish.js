import { Redirect, router } from 'expo-router';
import PublishItemScreen from '../../screens/PublishItemScreen';
import { useApp } from '../../context/AppContext';
export default function Publish() {
 const { session, refresh } = useApp(); if (!session) return <Redirect href="/login" />;
 return <PublishItemScreen token={session.token} userId={session.userId} onBack={() => router.back()} onCreated={() => { refresh(); router.replace('/lookup'); }} />;
}
