import { getTenant, post } from './client'

export function getPartners() {
  return getTenant('/partners')
}

export function getPartnerInvitations() {
  return getTenant('/partners/invitations')
}

export function invitePartner(payload) {
  return post('/partners/invitations', payload)
}

export function acceptPartnerInvitation(invitationCode, payload) {
  return post(`/partners/invitations/${invitationCode}/accept`, payload)
}
