#!/usr/bin/env bash
set -euo pipefail

UTILISATEUR=jaayjend

if [ "$(id -u)" -ne 0 ]; then
  echo "Lance ce script en root : sudo bash preparer-serveur.sh"
  exit 1
fi
if [ ! -s /root/.ssh/authorized_keys ] && [ ! -s "/home/${SUDO_USER:-ubuntu}/.ssh/authorized_keys" ]; then
  echo "Aucune clé SSH trouvée sur le serveur. Ajoute ta clé avant : sans elle, tu serais enfermée dehors."
  exit 1
fi

apt-get update
DEBIAN_FRONTEND=noninteractive apt-get -y upgrade
DEBIAN_FRONTEND=noninteractive apt-get install -y docker.io docker-compose-v2 ufw fail2ban unattended-upgrades rsync openssl

if ! id "$UTILISATEUR" >/dev/null 2>&1; then
  adduser --disabled-password --gecos "" "$UTILISATEUR"
fi
usermod -aG docker "$UTILISATEUR"
install -d -m 700 -o "$UTILISATEUR" -g "$UTILISATEUR" "/home/$UTILISATEUR/.ssh"
for source in /root/.ssh/authorized_keys "/home/${SUDO_USER:-ubuntu}/.ssh/authorized_keys"; do
  if [ -s "$source" ]; then
    cat "$source" >> "/home/$UTILISATEUR/.ssh/authorized_keys"
  fi
done
sort -u -o "/home/$UTILISATEUR/.ssh/authorized_keys" "/home/$UTILISATEUR/.ssh/authorized_keys"
chown "$UTILISATEUR:$UTILISATEUR" "/home/$UTILISATEUR/.ssh/authorized_keys"
chmod 600 "/home/$UTILISATEUR/.ssh/authorized_keys"

cat > /etc/ssh/sshd_config.d/10-jaayjend.conf <<FIN
PermitRootLogin no
PasswordAuthentication no
KbdInteractiveAuthentication no
MaxAuthTries 3
FIN
systemctl reload ssh || systemctl reload sshd

ufw default deny incoming
ufw default allow outgoing
ufw allow OpenSSH
ufw allow 80/tcp
ufw allow 443/tcp
ufw allow 443/udp
ufw --force enable

systemctl enable --now fail2ban
dpkg-reconfigure -f noninteractive unattended-upgrades

if [ "$(swapon --show | wc -l)" -eq 0 ]; then
  fallocate -l 2G /swapfile
  chmod 600 /swapfile
  mkswap /swapfile
  swapon /swapfile
  echo '/swapfile none swap sw 0 0' >> /etc/fstab
fi

install -d -m 700 -o "$UTILISATEUR" -g "$UTILISATEUR" /var/sauvegardes/jaayjend
cat > /etc/cron.d/jaayjend-sauvegarde <<FIN
30 2 * * * $UTILISATEUR cd /home/$UTILISATEUR/plateforme/deploiement && ./sauvegarder.sh >> /var/sauvegardes/jaayjend/journal.log 2>&1
FIN

echo
echo "Serveur prêt. Désormais, connecte-toi avec : ssh $UTILISATEUR@<adresse du serveur>"
echo "La connexion root et les mots de passe SSH sont coupés."
