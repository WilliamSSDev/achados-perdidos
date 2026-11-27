import { Redirect, router } from 'expo-router';
import LookupItemsScreen from '../../screens/lookupItemsScreen';
import { useApp } from '../../context/AppContext';
export default function Lookup() {
  const { session, profile, setSelectedItem, revision } = useApp();
  if (!session) return <Redirect href="/login" />;
  return <LookupItemsScreen token={session.token} revision={revision} profile={profile} onProfilePress={() => router.push('/profile')} onPublishItem={() => router.push('/publish')} onItemPress={(item) => { setSelectedItem(item); router.push({ pathname: '/detail', params: { id: String(item.id) } }); }} />;
}
