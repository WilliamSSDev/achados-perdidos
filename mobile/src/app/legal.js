import { Text, View } from 'react-native';
import { router } from 'expo-router';
import Page, { ui } from '../../components/Page';
export default function Legal() { return <Page title="Termos e privacidade" onBack={() => router.canGoBack() ? router.back() : router.replace('/register')}>
{[
 ['Finalidade acadêmica', 'Este aplicativo organiza anúncios de objetos perdidos e encontrados e permite conversas entre interessados. Não garante a identificação do proprietário nem a recuperação de objetos.'],
 ['Uso responsável', 'Publique informações verdadeiras e somente imagens que você tenha autorização para usar. Não publique documentos completos, números pessoais ou conteúdo ofensivo. Confirme características do objeto antes de combinar uma entrega e prefira locais públicos.'],
 ['Dados da conta', 'Nome, e-mail, telefone, cidade e senha são usados no cadastro e na autenticação. A senha é armazenada por meio de hash. Nome, cidade e foto de perfil podem ser vistos por outros usuários autenticados; e-mail e telefone não são publicados nos anúncios.'],
 ['Anúncios e mensagens', 'Anúncios ficam visíveis a usuários autenticados. Mensagens são armazenadas no servidor e disponibilizadas aos participantes da conversa. Não há promessa de criptografia ponta a ponta.'],
 ['Ambiente de apresentação', 'No modo demo, os dados ficam em um banco local separado e as contas iniciais são fictícias. Use somente informações fictícias durante a gravação.'],
 ['Limites e atendimento', 'Esta é uma versão acadêmica. Solicitações sobre dados e relatos de uso indevido devem ser encaminhados à equipe responsável pelo projeto ou ao orientador pelo canal institucional usado na apresentação. Uma disponibilização pública exige definição desse canal, da retenção dos dados e das responsabilidades de operação.']
].map(([title, body]) => <View key={title} style={ui.card}><Text style={[ui.text, { fontWeight: '700' }]}>{title}</Text><Text style={ui.muted}>{body}</Text></View>)}
</Page>; }
