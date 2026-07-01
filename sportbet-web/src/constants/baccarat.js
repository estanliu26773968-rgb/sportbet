export const BC_MAIN_BETS = [
  { code: 'PLAYER', label: '闲', oddsHint: '1', group: 'main' },
  { code: 'BANKER', label: '庄', oddsHint: '0.95', group: 'main' },
  { code: 'TIE', label: '和', oddsHint: '8', group: 'main' },
]

export const BC_PAIR_BETS = [
  { code: 'PLAYER_PAIR', label: '闲对', oddsHint: '11', group: 'pair' },
  { code: 'BANKER_PAIR', label: '庄对', oddsHint: '11', group: 'pair' },
  { code: 'ANY_PAIR', label: '任意对子', oddsHint: '5', group: 'pair' },
  { code: 'PERFECT_PAIR', label: '完美对子', oddsHint: '25', group: 'pair' },
]

export const BC_BONUS_BETS = [
  { code: 'LUCKY_6', label: '幸运6', oddsHint: '12/20', group: 'bonus' },
  { code: 'SUPER_6', label: '超级6', oddsHint: '15', group: 'bonus' },
  { code: 'PANDA_8', label: '熊猫8', oddsHint: '25', group: 'bonus' },
  { code: 'DRAGON_BONUS', label: '龙宝', oddsHint: '1-30', group: 'bonus' },
]

export const BC_ALL_BET_AREAS = [...BC_MAIN_BETS, ...BC_PAIR_BETS, ...BC_BONUS_BETS]

export const BC_RESULT_LABEL = {
  BANKER: '庄赢',
  PLAYER: '闲赢',
  TIE: '和局',
}

export const BC_SIDE_HIT_LABEL = {
  bankerPair: '庄对',
  playerPair: '闲对',
  anyPair: '任意对',
  perfectPair: '完美对',
  luckySix: '幸运6',
  superSix: '超级6',
  pandaEight: '熊猫8',
}
