import { ActivityIndicator, Pressable, Text } from 'react-native';
import { router } from 'expo-router';
import Page, { ui } from './Page';
export default function LoadingPage({ loading, error, retry }) { return <Page title="Anúncio" onBack={() => router.canGoBack() ? router.back() : router.replace('/lookup')}>{loading ? <ActivityIndicator color="#2868F0" /> : <><Text style={ui.error}>{error || 'Anúncio não encontrado.'}</Text><Pressable onPress={retry}><Text style={ui.link}>Tentar novamente</Text></Pressable></>}</Page>; }
