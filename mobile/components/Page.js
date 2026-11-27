import { KeyboardAvoidingView, Platform, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { SafeAreaView } from 'react-native-safe-area-context';
import { StatusBar } from 'expo-status-bar';
export default function Page({ title, subtitle, onBack, children }) {
  return <SafeAreaView style={ui.safe}><StatusBar style="dark" /><KeyboardAvoidingView style={ui.frame} behavior={Platform.OS === 'ios' ? 'padding' : undefined}><ScrollView contentContainerStyle={ui.content} keyboardShouldPersistTaps="handled"><View style={ui.heading}><Pressable onPress={onBack} accessibilityRole="button" accessibilityLabel="Voltar" style={ui.back}><Text style={ui.arrow}>‹</Text></Pressable><View style={{ flex: 1, minWidth: 0 }}><Text style={ui.title}>{title}</Text>{Boolean(subtitle) && <Text style={ui.muted}>{subtitle}</Text>}</View></View>{children}</ScrollView></KeyboardAvoidingView></SafeAreaView>;
}
export const ui = StyleSheet.create({
  safe: { flex: 1, backgroundColor: '#F0F4FF', alignItems: 'center' }, frame: { flex: 1, width: '100%', maxWidth: 560 }, content: { padding: 24, paddingBottom: 40 },
  heading: { flexDirection: 'row', gap: 12, alignItems: 'center', marginBottom: 24 }, back: { width: 44, height: 44, borderRadius: 16, backgroundColor: '#FFFFFF', alignItems: 'center', justifyContent: 'center' }, arrow: { fontSize: 30, color: '#2868F0' }, title: { fontSize: 22, fontWeight: '800', color: '#07152D' },
  card: { backgroundColor: '#FFFFFF', borderRadius: 18, padding: 18, marginBottom: 12, gap: 8 }, text: { color: '#14213A', fontSize: 15, lineHeight: 23 }, muted: { color: '#64748B', fontSize: 13, lineHeight: 20 }, label: { color: '#14213A', marginBottom: 8, fontWeight: '600', marginTop: 16 },
  input: { minHeight: 50, borderWidth: 1, borderColor: '#C9D8F2', borderRadius: 14, backgroundColor: '#FFFFFF', padding: 14, color: '#07152D', fontSize: 15, minWidth: 0 }, button: { minHeight: 52, padding: 14, backgroundColor: '#2868F0', borderRadius: 16, alignItems: 'center', justifyContent: 'center', marginTop: 16 }, buttonText: { color: '#FFFFFF', fontSize: 15, fontWeight: '700', textAlign: 'center' }, link: { color: '#165DDE', fontWeight: '600', paddingVertical: 10 }, error: { color: '#BB2039', lineHeight: 20, marginVertical: 12 }, disabled: { opacity: 0.5 },
});
