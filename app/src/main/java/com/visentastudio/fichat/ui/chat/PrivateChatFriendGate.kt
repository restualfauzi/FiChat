package com.visentastudio.fichat.ui.chat

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.visentastudio.fichat.ui.localization.LanguageManager
import com.visentastudio.fichat.ui.localization.SocialStrings
import com.visentastudio.fichat.ui.theme.FiBorder
import com.visentastudio.fichat.ui.theme.FiMeshConnected
import com.visentastudio.fichat.ui.theme.FiPrimary
import com.visentastudio.fichat.ui.theme.FiSecondaryText
import com.visentastudio.fichat.ui.theme.FiSurface
import com.visentastudio.fichat.ui.theme.FiSurfaceVariant
import com.visentastudio.fichat.ui.theme.FiTypography
import com.visentastudio.fichat.ui.theme.IosSystemRed

private data class PrivateChatGateStrings(
    val blockedTitle: String,
    val blockedDesc: String,
    val incomingTitle: (String) -> String,
    val incomingDesc: String,
    val outgoingTitle: String,
    val outgoingDesc: (String) -> String,
    val notFriendsTitle: String,
    val notFriendsDesc: (String) -> String,
    val meshNotice: String,
    val meshIncomingNotice: String
)

private fun privateChatGateStringsFor(languageCode: String): PrivateChatGateStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> PrivateChatGateStrings(
            blockedTitle = "Kontak diblokir",
            blockedDesc = "Kamu tidak dapat mengirim pesan ke kontak ini.",
            incomingTitle = { name -> "$name ingin berteman" },
            incomingDesc = "Terima permintaan pertemanan untuk mulai chat pribadi.",
            outgoingTitle = "Permintaan pertemanan terkirim",
            outgoingDesc = { name -> "Menunggu $name menerima permintaanmu sebelum bisa chat." },
            notFriendsTitle = "Belum berteman",
            notFriendsDesc = { name -> "Tambahkan $name sebagai teman untuk mulai chat pribadi online." },
            meshNotice = "Mode Mesh offline • Tambah teman untuk chat online",
            meshIncomingNotice = "Mode Mesh offline • Permintaan pertemanan masuk"
        )
        "ms" -> PrivateChatGateStrings(
            blockedTitle = "Kenalan disekat",
            blockedDesc = "Anda tidak boleh menghantar mesej kepada kenalan ini.",
            incomingTitle = { name -> "$name ingin berkawan" },
            incomingDesc = "Terima permintaan rakan untuk memulakan sembang peribadi.",
            outgoingTitle = "Permintaan rakan dihantar",
            outgoingDesc = { name -> "Menunggu $name menerima permintaan anda sebelum bersembang." },
            notFriendsTitle = "Belum berkawan",
            notFriendsDesc = { name -> "Tambah $name sebagai rakan untuk sembang peribadi dalam talian." },
            meshNotice = "Mod Mesh luar talian • Tambah rakan untuk sembang dalam talian",
            meshIncomingNotice = "Mod Mesh luar talian • Permintaan rakan masuk"
        )
        "es" -> PrivateChatGateStrings(
            blockedTitle = "Contacto bloqueado",
            blockedDesc = "No puedes enviar mensajes a este contacto.",
            incomingTitle = { name -> "$name quiere conectar" },
            incomingDesc = "Acepta esta solicitud de amistad para iniciar un chat privado.",
            outgoingTitle = "Solicitud de amistad enviada",
            outgoingDesc = { name -> "Esperando a que $name acepte antes de chatear." },
            notFriendsTitle = "Aún no son amigos",
            notFriendsDesc = { name -> "Añade a $name como amigo para iniciar un chat privado online." },
            meshNotice = "Modo Mesh offline • Añade amigo para chat online",
            meshIncomingNotice = "Modo Mesh offline • Solicitud de amistad recibida"
        )
        "pt" -> PrivateChatGateStrings(
            blockedTitle = "Contato bloqueado",
            blockedDesc = "Você não pode enviar mensagens para este contato.",
            incomingTitle = { name -> "$name quer conectar" },
            incomingDesc = "Aceite este pedido de amizade para iniciar um chat privado.",
            outgoingTitle = "Pedido de amizade enviado",
            outgoingDesc = { name -> "Aguardando $name aceitar antes de conversar." },
            notFriendsTitle = "Ainda não são amigos",
            notFriendsDesc = { name -> "Adicione $name como amigo para iniciar um chat privado online." },
            meshNotice = "Modo Mesh offline • Adicione para chat online",
            meshIncomingNotice = "Modo Mesh offline • Pedido de amizade recebido"
        )
        "fr" -> PrivateChatGateStrings(
            blockedTitle = "Contact bloqué",
            blockedDesc = "Vous ne pouvez pas envoyer de messages à ce contact.",
            incomingTitle = { name -> "$name veut se connecter" },
            incomingDesc = "Acceptez cette demande d'ami pour démarrer une discussion privée.",
            outgoingTitle = "Demande d'ami envoyée",
            outgoingDesc = { name -> "En attente de l'acceptation de $name pour discuter." },
            notFriendsTitle = "Pas encore amis",
            notFriendsDesc = { name -> "Ajoutez $name comme ami pour démarrer un chat privé en ligne." },
            meshNotice = "Mode Mesh hors ligne • Ajoutez en ami pour le chat en ligne",
            meshIncomingNotice = "Mode Mesh hors ligne • Demande d'ami reçue"
        )
        "de" -> PrivateChatGateStrings(
            blockedTitle = "Kontakt blockiert",
            blockedDesc = "Du kannst diesem Kontakt keine Nachrichten senden.",
            incomingTitle = { name -> "$name möchte sich verbinden" },
            incomingDesc = "Nimm diese Freundschaftsanfrage an, um privat zu chatten.",
            outgoingTitle = "Freundschaftsanfrage gesendet",
            outgoingDesc = { name -> "Warte, bis $name annimmt, bevor du schreiben kannst." },
            notFriendsTitle = "Noch keine Freunde",
            notFriendsDesc = { name -> "Füge $name als Freund hinzu, um online privat zu chatten." },
            meshNotice = "Offline-Mesh-Modus • Für Online-Chat als Freund hinzufügen",
            meshIncomingNotice = "Offline-Mesh-Modus • Eingehende Freundschaftsanfrage"
        )
        "ru" -> PrivateChatGateStrings(
            blockedTitle = "Контакт заблокирован",
            blockedDesc = "Вы не можете отправлять сообщения этому контакту.",
            incomingTitle = { name -> "$name хочет добавиться" },
            incomingDesc = "Примите запрос в друзья, чтобы начать личный чат.",
            outgoingTitle = "Запрос в друзья отправлен",
            outgoingDesc = { name -> "Ожидание подтверждения от $name перед началом чата." },
            notFriendsTitle = "Вы ещё не друзья",
            notFriendsDesc = { name -> "Добавьте $name в друзья, чтобы начать онлайн-переписку." },
            meshNotice = "Офлайн-режим Mesh • Добавьте в друзья для онлайн-чата",
            meshIncomingNotice = "Офлайн-режим Mesh • Входящий запрос в друзья"
        )
        "tr" -> PrivateChatGateStrings(
            blockedTitle = "Kişi engellendi",
            blockedDesc = "Bu kişiye mesaj gönderemezsiniz.",
            incomingTitle = { name -> "$name bağlantı kurmak istiyor" },
            incomingDesc = "Özel sohbet başlatmak için bu arkadaşlık isteğini kabul edin.",
            outgoingTitle = "Arkadaşlık isteği gönderildi",
            outgoingDesc = { name -> "Mesajlaşmadan önce $name onaylamasını bekliyorsunuz." },
            notFriendsTitle = "Henüz arkadaş değilsiniz",
            notFriendsDesc = { name -> "Çevrimiçi özel sohbet için $name kişisini ekleyin." },
            meshNotice = "Çevrimdışı Mesh modu • Çevrimiçi sohbet için arkadaş ekle",
            meshIncomingNotice = "Çevrimdışı Mesh modu • Gelen arkadaşlık isteği"
        )
        "zh" -> PrivateChatGateStrings(
            blockedTitle = "已屏蔽该联系人",
            blockedDesc = "你无法向此联系人发送消息。",
            incomingTitle = { name -> "$name 想添加你为好友" },
            incomingDesc = "接受此好友请求即可开始私聊。",
            outgoingTitle = "好友请求已发送",
            outgoingDesc = { name -> "等待 $name 接受后即可发送消息。" },
            notFriendsTitle = "还不是好友",
            notFriendsDesc = { name -> "将 $name 添加为好友即可开始在线私聊。" },
            meshNotice = "离线 Mesh 模式 • 添加好友以开启在线聊天",
            meshIncomingNotice = "离线 Mesh 模式 • 收到新的好友请求"
        )
        "ja" -> PrivateChatGateStrings(
            blockedTitle = "ブロック中の連絡先",
            blockedDesc = "この連絡先にはメッセージを送信できません。",
            incomingTitle = { name -> "${name}からの友達申請" },
            incomingDesc = "プライベートチャットを始めるには承認してください。",
            outgoingTitle = "友達申請を送信しました",
            outgoingDesc = { name -> "${name}が承認するまでメッセージを送信できません。" },
            notFriendsTitle = "まだ友達ではありません",
            notFriendsDesc = { name -> "オンライン私信を始めるには${name}を友達に追加してください。" },
            meshNotice = "オフラインMeshモード • オンラインチャットは友達追加で解放",
            meshIncomingNotice = "オフラインMeshモード • 友達申請が届いています"
        )
        "ko" -> PrivateChatGateStrings(
            blockedTitle = "차단된 연락처",
            blockedDesc = "이 연락처에 메시지를 보낼 수 없습니다.",
            incomingTitle = { name -> "${name}님의 친구 요청" },
            incomingDesc = "개인 채팅을 시작하려면 친구 요청을 수락하세요.",
            outgoingTitle = "친구 요청 보냄",
            outgoingDesc = { name -> "${name}님이 수락할 때까지 메시지를 보낼 수 없습니다." },
            notFriendsTitle = "아직 친구가 아닙니다",
            notFriendsDesc = { name -> "온라인 개인 채팅을 시작하려면 ${name}님을 친구로 추가하세요." },
            meshNotice = "오프라인 Mesh 모드 • 온라인 채팅은 친구 추가 필요",
            meshIncomingNotice = "오프라인 Mesh 모드 • 받은 친구 요청이 있습니다"
        )
        "th" -> PrivateChatGateStrings(
            blockedTitle = "บล็อกผู้ติดต่อแล้ว",
            blockedDesc = "คุณไม่สามารถส่งข้อความถึงผู้ติดต่อนี้ได้",
            incomingTitle = { name -> "$name ต้องการเชื่อมต่อ" },
            incomingDesc = "ยอมรับคำขอเป็นเพื่อนเพื่อเริ่มแชทส่วนตัว",
            outgoingTitle = "ส่งคำขอเป็นเพื่อนแล้ว",
            outgoingDesc = { name -> "รอ $name ตอบรับก่อนจึงจะส่งข้อความได้" },
            notFriendsTitle = "ยังไม่ได้เป็นเพื่อนกัน",
            notFriendsDesc = { name -> "เพิ่ม $name เป็นเพื่อนเพื่อเริ่มแชทส่วนตัวออนไลน์" },
            meshNotice = "โหมด Mesh ออฟไลน์ • เพิ่มเพื่อนเพื่อแชทออนไลน์",
            meshIncomingNotice = "โหมด Mesh ออฟไลน์ • มีคำขอเป็นเพื่อนเข้ามา"
        )
        "vi" -> PrivateChatGateStrings(
            blockedTitle = "Đã chặn liên hệ",
            blockedDesc = "Bạn không thể gửi tin nhắn cho liên hệ này.",
            incomingTitle = { name -> "$name muốn kết nối" },
            incomingDesc = "Chấp nhận lời mời kết bạn để bắt đầu trò chuyện riêng.",
            outgoingTitle = "Đã gửi lời mời kết bạn",
            outgoingDesc = { name -> "Đang chờ $name chấp nhận trước khi có thể nhắn tin." },
            notFriendsTitle = "Chưa là bạn bè",
            notFriendsDesc = { name -> "Thêm $name làm bạn để bắt đầu trò chuyện riêng trực tuyến." },
            meshNotice = "Chế độ Mesh ngoại tuyến • Kết bạn để trò chuyện trực tuyến",
            meshIncomingNotice = "Chế độ Mesh ngoại tuyến • Có lời mời kết bạn"
        )
        "hi" -> PrivateChatGateStrings(
            blockedTitle = "संपर्क अवरुद्ध है",
            blockedDesc = "आप इस संपर्क को संदेश नहीं भेज सकते।",
            incomingTitle = { name -> "$name जुड़ना चाहते हैं" },
            incomingDesc = "निजी चैट शुरू करने के लिए मित्र अनुरोध स्वीकार करें।",
            outgoingTitle = "मित्र अनुरोध भेजा गया",
            outgoingDesc = { name -> "संदेश भेजने से पहले $name की स्वीकृति की प्रतीक्षा है।" },
            notFriendsTitle = "अभी मित्र नहीं हैं",
            notFriendsDesc = { name -> "ऑनलाइन निजी चैट के लिए $name को मित्र के रूप में जोड़ें।" },
            meshNotice = "ऑफलाइन Mesh मोड • ऑनलाइन चैट के लिए मित्र जोड़ें",
            meshIncomingNotice = "ऑफलाइन Mesh मोड • नया मित्र अनुरोध आया है"
        )
        "ar" -> PrivateChatGateStrings(
            blockedTitle = "جهة اتصال محظورة",
            blockedDesc = "لا يمكنك إرسال رسائل إلى جهة الاتصال هذه.",
            incomingTitle = { name -> "يرغب $name بالتواصل" },
            incomingDesc = "اقبل طلب الصداقة لبدء الدردشة الخاصة.",
            outgoingTitle = "تم إرسال طلب الصداقة",
            outgoingDesc = { name -> "بانتظار قبول $name قبل التمكن من المراسلة." },
            notFriendsTitle = "لستما صديقين بعد",
            notFriendsDesc = { name -> "أضف $name كصديق لبدء الدردشة الخاصة عبر الإنترنت." },
            meshNotice = "وضع Mesh دون إنترنت • أضف كصديق للدردشة عبر الإنترنت",
            meshIncomingNotice = "وضع Mesh دون إنترنت • يوجد طلب صداقة وارد"
        )
        else -> PrivateChatGateStrings(
            blockedTitle = "Contact blocked",
            blockedDesc = "You can't send messages to this contact.",
            incomingTitle = { name -> "$name wants to connect" },
            incomingDesc = "Accept this friend request to start a private chat.",
            outgoingTitle = "Friend request sent",
            outgoingDesc = { name -> "Waiting for $name to accept before you can message." },
            notFriendsTitle = "Not friends yet",
            notFriendsDesc = { name -> "Add $name as a friend to start a private online chat." },
            meshNotice = "Offline Mesh mode • Add friend for online chat",
            meshIncomingNotice = "Offline Mesh mode • Incoming friend request"
        )
    }
}

@Composable
fun PrivateChatFriendGateBar(
    contactName: String,
    isBlocked: Boolean,
    hasIncomingRequest: Boolean,
    hasOutgoingRequest: Boolean,
    socialStrings: SocialStrings,
    languageCode: String,
    onAddFriend: () -> Unit,
    onAcceptRequest: () -> Unit,
    onDeclineRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gateStrings = remember(languageCode) { privateChatGateStringsFor(languageCode) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(FiSurface)
    ) {
        HorizontalDivider(color = FiBorder, thickness = 0.6.dp)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                isBlocked -> {
                    Surface(
                        shape = CircleShape,
                        color = IosSystemRed.copy(alpha = 0.1f),
                        border = BorderStroke(0.6.dp, IosSystemRed.copy(alpha = 0.25f)),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Block,
                                contentDescription = gateStrings.blockedTitle,
                                tint = IosSystemRed,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = gateStrings.blockedTitle,
                        style = FiTypography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = gateStrings.blockedDesc,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }

                hasIncomingRequest -> {
                    Surface(
                        shape = CircleShape,
                        color = FiSurfaceVariant,
                        border = BorderStroke(0.6.dp, FiBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAdd,
                                contentDescription = gateStrings.incomingTitle(contactName),
                                tint = FiPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = gateStrings.incomingTitle(contactName),
                        style = FiTypography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = gateStrings.incomingDesc,
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDeclineRequest,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(0.75.dp, FiBorder),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = IosSystemRed),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("private_chat_decline_friend_button")
                        ) {
                            Text(
                                text = socialStrings.decline,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Button(
                            onClick = onAcceptRequest,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = FiMeshConnected,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("private_chat_accept_friend_button")
                        ) {
                            Text(
                                text = socialStrings.accept,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                hasOutgoingRequest -> {
                    Surface(
                        shape = CircleShape,
                        color = FiSurfaceVariant,
                        border = BorderStroke(0.6.dp, FiBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.HourglassTop,
                                contentDescription = socialStrings.friendRequestSent,
                                tint = FiSecondaryText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = gateStrings.outgoingTitle,
                        style = FiTypography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = gateStrings.outgoingDesc(contactName),
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = FiSurfaceVariant,
                        border = BorderStroke(0.6.dp, FiBorder)
                    ) {
                        Text(
                            text = socialStrings.friendRequestSent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = FiSecondaryText,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                else -> {
                    Surface(
                        shape = CircleShape,
                        color = FiSurfaceVariant,
                        border = BorderStroke(0.6.dp, FiBorder),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PersonAdd,
                                contentDescription = gateStrings.notFriendsTitle,
                                tint = FiPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = gateStrings.notFriendsTitle,
                        style = FiTypography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FiPrimary,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = gateStrings.notFriendsDesc(contactName),
                        style = FiTypography.bodySmall,
                        color = FiSecondaryText,
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onAddFriend,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FiPrimary,
                            contentColor = FiSurface
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("private_chat_add_friend_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = socialStrings.sendRequestButton,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OfflineMeshNonFriendNoticeStrip(
    hasIncomingRequest: Boolean,
    hasOutgoingRequest: Boolean,
    socialStrings: SocialStrings,
    languageCode: String,
    onAddFriend: () -> Unit,
    onAcceptRequest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gateStrings = remember(languageCode) { privateChatGateStringsFor(languageCode) }
    Column(modifier = modifier.fillMaxWidth().background(FiSurface)) {
        HorizontalDivider(color = FiBorder, thickness = 0.5.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(FiMeshConnected)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (hasIncomingRequest) gateStrings.meshIncomingNotice else gateStrings.meshNotice,
                style = FiTypography.labelSmall,
                color = FiSecondaryText,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            when {
                hasIncomingRequest -> {
                    TextButton(
                        onClick = onAcceptRequest,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mesh_notice_accept_friend_button")
                    ) {
                        Text(
                            text = socialStrings.accept,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FiMeshConnected
                        )
                    }
                }
                hasOutgoingRequest -> {
                    Text(
                        text = socialStrings.friendRequestSent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = FiSecondaryText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                    )
                }
                else -> {
                    TextButton(
                        onClick = onAddFriend,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("mesh_notice_add_friend_button")
                    ) {
                        Text(
                            text = socialStrings.addFriend,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FiPrimary
                        )
                    }
                }
            }
        }
    }
}
