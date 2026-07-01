import { defineStore } from 'pinia'
import * as promotionApi from '../api/promotion.js'
import * as agentCommissionApi from '../api/agentCommission.js'

const EMPTY_TEAM = {
  inviteCode: '',
  inviteLink: '',
  qrCodeUrl: '',
  directMemberCount: 0,
  teamCount: 0,
  todayNewMembers: 0,
  activeMemberCount: 0,
  totalCommission: 0,
  todayCommission: 0,
  directMembers: [],
}

const EMPTY_PROGRESS = {
  activityId: null,
  activityName: '',
  countdownSeconds: null,
  directMemberCount: 0,
  qualifiedCount: 0,
  highestCompletedLevelName: '',
  nextLevelName: '',
  referralsGap: null,
  estimatedRewardAmount: 0,
  tiers: [],
  claimedRecords: [],
}

export const usePromotionStore = defineStore('promotion', {
  state: () => ({
    team: { ...EMPTY_TEAM },
    rewardActivities: [],
    rewardConfigs: [],
    rewardProgressList: [],
    rewardProgress: { ...EMPTY_PROGRESS },
    teamReport: null,
    loading: false,
    rewardLoading: false,
    teamLoading: false,
  }),

  actions: {
    async fetchTeam() {
      this.loading = true
      try {
        const res = await promotionApi.getPromotionTeam()
        this.team = { ...EMPTY_TEAM, ...(res.data.data ?? {}) }
      } catch {
        this.team = { ...EMPTY_TEAM }
      } finally {
        this.loading = false
      }
    },

    async fetchRewardData(activityId) {
      this.rewardLoading = true
      try {
        const [activityRes, progressRes] = await Promise.all([
          promotionApi.getRewardActivities(),
          promotionApi.getRewardProgress(activityId),
        ])
        this.rewardActivities = activityRes.data.data ?? []
        const progressList = progressRes.data.data ?? []
        this.rewardProgressList = progressList
        this.rewardProgress = progressList[0]
          ? { ...EMPTY_PROGRESS, ...progressList[0] }
          : { ...EMPTY_PROGRESS }
        const activeId = activityId ?? this.rewardProgress.activityId
        if (activeId) {
          const configRes = await promotionApi.getRewardConfigs(activeId)
          this.rewardConfigs = configRes.data.data ?? []
        } else {
          this.rewardConfigs = []
        }
      } catch {
        this.rewardActivities = []
        this.rewardConfigs = []
        this.rewardProgressList = []
        this.rewardProgress = { ...EMPTY_PROGRESS }
      } finally {
        this.rewardLoading = false
      }
    },

    async claimReward(configId, activityId) {
      await promotionApi.claimReward(configId, activityId)
      await this.fetchRewardData(activityId)
    },

    async fetchTeamReport() {
      this.teamLoading = true
      try {
        const res = await agentCommissionApi.getAgentTeamReport()
        this.teamReport = res.data.data ?? null
      } catch {
        this.teamReport = null
      } finally {
        this.teamLoading = false
      }
    },
  },
})
