import nacl from 'tweetnacl';
import { blake2bInit, blake2bUpdate, blake2bFinal } from 'blakejs';

function base64ToUint8(b64: string): Uint8Array {
  const bin = atob(b64.replace(/\s/g, ''));
  const out = new Uint8Array(bin.length);
  for (let i = 0; i < bin.length; i++) out[i] = bin.charCodeAt(i);
  return out;
}

function uint8ToBase64(bytes: Uint8Array): string {
  let bin = '';
  for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
  return btoa(bin);
}

export function encryptGitHubSecret(base64PublicKey: string, secretValue: string): string {
  const recipientPub = base64ToUint8(base64PublicKey);
  const ephemeral = nacl.box.keyPair();
  const ctx = blake2bInit(nacl.box.nonceLength);
  blake2bUpdate(ctx, ephemeral.publicKey);
  blake2bUpdate(ctx, recipientPub);
  const nonce = blake2bFinal(ctx);

  const msg = new TextEncoder().encode(secretValue);
  const encrypted = nacl.box(msg, nonce, recipientPub, ephemeral.secretKey);
  const sealed = new Uint8Array(ephemeral.publicKey.length + encrypted.length);
  sealed.set(ephemeral.publicKey, 0);
  sealed.set(encrypted, ephemeral.publicKey.length);
  return uint8ToBase64(sealed);
}
