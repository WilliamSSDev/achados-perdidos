import { Pressable, Text, View } from 'react-native';
import { Redirect, router } from 'expo-router';
import { useApp } from '../../context/AppContext';
import Page, { ui } from '../../components/Page';
export default function Settings() {
 const { session, logout } = useApp(); if (!session) return <Redirect href="/login" />;
 return <Page title="Configurações" onBack={() => router.back()}><View style={ui.card}><Text style={ui.text}>Sua conta</Text><Text style={ui.muted}>{session.email}</Text><Pressable onPress={() => router.push('/edit-profile')}><Text style={ui.link}>Editar nome, cidade e foto</Text></Pressable></View><Pressable style={ui.card} onPress={() => router.push('/legal')}><Text style={ui.link}>Termos de uso e privacidade</Text></Pressable><View style={ui.card}><Text style={ui.text}>Sobre o aplicativo</Text><Text style={ui.muted}>Achados & Perdidos — versão acadêmica 1.0. Desenvolvido por William Sampaio Souza, Alan Gonzaga Teles e Enzo Rifonas.</Text></View><Pressable style={ui.button} onPress={() => { logout(); router.replace('/login'); }}><Text style={ui.buttonText}>Sair da conta</Text></Pressable></Page>;
}
