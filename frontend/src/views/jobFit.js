function decode(value, fallback) {
  try { return typeof value === 'string' ? JSON.parse(value) : value ?? fallback }
  catch { return fallback }
}
function tags(value) {
  const list = decode(value, [])
  return Array.isArray(list) ? [...new Set(list.map(s => String(s).trim().toLowerCase()).filter(Boolean))] : []
}
function education(value) {
  const level = String(value || '').replace('专科','大专')
  return ['中专','大专','本科','硕士','博士'].findIndex(key => level.includes(key))
}

// 求职者端独立计算，不改变招聘方评分和历史反馈。
export function evaluateJob(job, resume, record) {
  if (!resume) return {}
  const known = new Set(tags(resume.skillsJson))
  const required = tags(job.requiredSkillsJson)
  const bonus = tags(job.bonusSkillsJson).filter(s => !required.includes(s))
  const ratio = list => list.filter(s => known.has(s)).length / list.length
  const requiredShare = required.length && bonus.length ? 0.8 : required.length ? 1 : 0
  const skill = !required.length && !bonus.length ? null : Math.round(100 * (
    (required.length ? requiredShare * ratio(required) : 0) +
    (bonus.length ? (1 - requiredShare) * ratio(bonus) : 0)))
  const all = [...required, ...bonus]
  const hit = all.filter(s => known.has(s)), missing = all.filter(s => !known.has(s))
  const reasons = []
  let points = 35 + 0.4 * (skill ?? 50)
  const degree = education(resume.highestEducation), minimum = education(job.minEducation)
  if (minimum >= 0 && degree >= 0) {
    const delta = degree - minimum
    const add = delta < 0 ? -32 : delta === 0 ? 5 : 13
    points += add
    reasons.push(resume.highestEducation + ' / 要求' + job.minEducation + '（' + (add > 0 ? '+' : '') + add + '）')
  } else if (minimum >= 0) reasons.push('学历待核实')
  const years = Number(job.minWorkYears)
  if (years > 0 && resume.workYears != null) {
    const diff = Number(resume.workYears) - years
    const add = diff < 0 ? -Math.min(28, 12 + Math.abs(diff) * 5) : diff > 0 ? 10 : 5
    points += add
    reasons.push('经验 ' + resume.workYears + ' / 要求 ' + years + ' 年（' + (add > 0 ? '+' : '') + add + '）')
  } else if (years > 0) reasons.push('经验待核实')
  const dims = decode(record?.dimensionScoresJson, {})
  const delta = dims?.screeningAdjustment
  const ai = Number.isFinite(delta) && Math.abs(delta) <= 10 && !!dims.screeningReason
  if (ai) {
    points += delta
    reasons.push('AI ' + (delta >= 0 ? '+' : '') + delta + ' · ' + dims.screeningReason)
  }
  const chance = skill == null && minimum < 0 && !(years > 0) && !ai ? null
    : Math.max(1, Math.min(99, Math.round(points)))
  return { skill, chance, reasons, ai, hit, missing }
}
