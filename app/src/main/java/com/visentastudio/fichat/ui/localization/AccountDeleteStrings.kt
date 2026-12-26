package com.visentastudio.fichat.ui.localization

data class AccountDeleteFeedbackStrings(
    val deletingProgress: String,
    val requiresRecentLogin: String,
    val networkError: String,
    val genericFailed: String
)

fun accountDeleteFeedbackFor(languageCode: String): AccountDeleteFeedbackStrings {
    return when (LanguageManager.resolveEffectiveCode(languageCode)) {
        "id" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Menghapus akun & data...",
            requiresRecentLogin = "Demi keamanan, silakan keluar lalu masuk kembali sebelum menghapus akun.",
            networkError = "Tidak ada koneksi internet. Gagal menghapus akun dari server, data lokal tetap aman.",
            genericFailed = "Gagal menghapus akun dari server. Silakan coba lagi."
        )
        "ms" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Memadam akaun & data...",
            requiresRecentLogin = "Demi keselamatan, sila log keluar kemudian log masuk semula sebelum memadam akaun.",
            networkError = "Tiada sambungan internet. Gagal memadam akaun daripada pelayan, data tempatan dikekalkan.",
            genericFailed = "Gagal memadam akaun daripada pelayan. Sila cuba lagi."
        )
        "es" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Eliminando cuenta y datos...",
            requiresRecentLogin = "Por seguridad, cierra sesión y vuelve a iniciar sesión antes de eliminar tu cuenta.",
            networkError = "Sin conexión a internet. No se pudo eliminar la cuenta del servidor; los datos locales siguen seguros.",
            genericFailed = "No se pudo eliminar la cuenta del servidor. Inténtalo de nuevo."
        )
        "pt" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Excluindo conta e dados...",
            requiresRecentLogin = "Por segurança, saia e entre novamente antes de excluir sua conta.",
            networkError = "Sem conexão com a internet. Não foi possível excluir a conta do servidor; os dados locais foram mantidos.",
            genericFailed = "Falha ao excluir a conta do servidor. Tente novamente."
        )
        "fr" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Suppression du compte et des données...",
            requiresRecentLogin = "Par sécurité, déconnectez-vous puis reconnectez-vous avant de supprimer votre compte.",
            networkError = "Aucune connexion Internet. Impossible de supprimer le compte du serveur ; vos données locales restent en sécurité.",
            genericFailed = "Échec de la suppression du compte du serveur. Veuillez réessayer."
        )
        "de" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Konto & Daten werden gelöscht...",
            requiresRecentLogin = "Bitte melde dich aus Sicherheitsgründen ab und wieder an, bevor du dein Konto löschst.",
            networkError = "Keine Internetverbindung. Konto konnte nicht vom Server gelöscht werden; lokale Daten bleiben erhalten.",
            genericFailed = "Konto konnte nicht vom Server gelöscht werden. Bitte versuche es erneut."
        )
        "ru" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Удаление аккаунта и данных...",
            requiresRecentLogin = "В целях безопасности выйдите и войдите снова перед удалением аккаунта.",
            networkError = "Нет подключения к интернету. Не удалось удалить аккаунт на сервере; локальные данные сохранены.",
            genericFailed = "Не удалось удалить аккаунт на сервере. Повторите попытку."
        )
        "tr" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Hesap ve veriler siliniyor...",
            requiresRecentLogin = "Güvenlik için hesabınızı silmeden önce çıkış yapıp yeniden giriş yapın.",
            networkError = "İnternet bağlantısı yok. Hesap sunucudan silinemedi; yerel verileriniz korundu.",
            genericFailed = "Hesap sunucudan silinemedi. Lütfen tekrar deneyin."
        )
        "zh" -> AccountDeleteFeedbackStrings(
            deletingProgress = "正在删除账号和数据...",
            requiresRecentLogin = "出于安全考虑，请先退出登录并重新登录，然后再删除账号。",
            networkError = "无网络连接，无法从服务器删除账号；本地数据已安全保留。",
            genericFailed = "无法从服务器删除账号，请重试。"
        )
        "ja" -> AccountDeleteFeedbackStrings(
            deletingProgress = "アカウントとデータを削除しています...",
            requiresRecentLogin = "セキュリティのため、アカウントを削除する前に一度ログアウトして再ログインしてください。",
            networkError = "インターネット接続がありません。サーバーから削除できませんでしたが、ローカルデータは安全です。",
            genericFailed = "サーバーからアカウントを削除できませんでした。もう一度お試しください。"
        )
        "ko" -> AccountDeleteFeedbackStrings(
            deletingProgress = "계정 및 데이터 삭제 중...",
            requiresRecentLogin = "보안을 위해 계정을 삭제하기 전에 로그아웃 후 다시 로그인해 주세요.",
            networkError = "인터넷 연결이 없습니다. 서버에서 계정을 삭제할 수 없으며 로컬 데이터는 안전합니다.",
            genericFailed = "서버에서 계정을 삭제하지 못했습니다. 다시 시도해 주세요."
        )
        "th" -> AccountDeleteFeedbackStrings(
            deletingProgress = "กำลังลบบัญชีและข้อมูล...",
            requiresRecentLogin = "เพื่อความปลอดภัย โปรดออกจากระบบแล้วเข้าสู่ระบบใหม่อีกครั้งก่อนลบบัญชี",
            networkError = "ไม่มีการเชื่อมต่ออินเทอร์เน็ต ไม่สามารถลบบัญชีจากเซิร์ฟเวอร์ได้ ข้อมูลในเครื่องยังปลอดภัย",
            genericFailed = "ไม่สามารถลบบัญชีจากเซิร์ฟเวอร์ได้ โปรดลองอีกครั้ง"
        )
        "vi" -> AccountDeleteFeedbackStrings(
            deletingProgress = "Đang xóa tài khoản & dữ liệu...",
            requiresRecentLogin = "Vì lý do bảo mật, vui lòng đăng xuất rồi đăng nhập lại trước khi xóa tài khoản.",
            networkError = "Không có kết nối internet. Không thể xóa tài khoản khỏi máy chủ; dữ liệu cục bộ vẫn an toàn.",
            genericFailed = "Không thể xóa tài khoản khỏi máy chủ. Vui lòng thử lại."
        )
        "hi" -> AccountDeleteFeedbackStrings(
            deletingProgress = "खाता और डेटा हटाया जा रहा है...",
            requiresRecentLogin = "सुरक्षा के लिए, खाता हटाने से पहले कृपया साइन आउट करके फिर से साइन इन करें।",
            networkError = "इंटरनेट कनेक्शन नहीं है। सर्वर से खाता नहीं हटाया जा सका; स्थानीय डेटा सुरक्षित है।",
            genericFailed = "सर्वर से खाता हटाने में विफल। कृपया पुनः प्रयास करें।"
        )
        "ar" -> AccountDeleteFeedbackStrings(
            deletingProgress = "جارٍ حذف الحساب والبيانات...",
            requiresRecentLogin = "لأسباب أمنية، يرجى تسجيل الخروج ثم إعادة تسجيل الدخول قبل حذف حسابك.",
            networkError = "لا يوجد اتصال بالإنترنت. تعذر حذف الحساب من الخادم، وتم الاحتفاظ بالبيانات المحلية بأمان.",
            genericFailed = "فشل حذف الحساب من الخادم. يرجى المحاولة مرة أخرى."
        )
        else -> AccountDeleteFeedbackStrings(
            deletingProgress = "Deleting account & data...",
            requiresRecentLogin = "For security, please sign out and sign back in before deleting your account.",
            networkError = "No internet connection. Could not delete account from server; local data was kept safe.",
            genericFailed = "Failed to delete account from server. Please try again."
        )
    }
}
