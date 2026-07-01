export const BC_MAIN_BETS = [
  { code: 'PLAYER', label: '闲', oddsHint: '1' },
  { code: 'BANKER', label: '庄', oddsHint: '0.95' },
  { code: 'TIE', label: '和', oddsHint: '8' },
]

export const BC_PAIR_BETS = [
  { code: 'PLAYER_PAIR', label: '闲对', oddsHint: '11' },
  { code: 'BANKER_PAIR', label: '庄对', oddsHint: '11' },
  { code: 'ANY_PAIR', label: '任意对子', oddsHint: '5' },
  { code: 'PERFECT_PAIR', label: '完美对子', oddsHint: '25' },
]

export const BC_BONUS_BETS = [
  { code: 'LUCKY_6', label: '幸运6', oddsHint: '12/20' },
  { code: 'SUPER_6', label: '超级6', oddsHint: '15' },
  { code: 'PANDA_8', label: '熊猫8', oddsHint: '25' },
  { code: 'DRAGON_BONUS', label: '龙宝', oddsHint: '1-30' },
]

export const BC_ALL_BET_AREAS = [...BC_MAIN_BETS, ...BC_PAIR_BETS, ...BC_BONUS_BETS]

export const BC_RESULT_LABEL = {
  BANKER: '庄赢',
  PLAYER: '闲赢',
  TIE: '和局',
}
