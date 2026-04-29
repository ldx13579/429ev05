export interface User {
  id: number
  username: string
  nickname: string
  avatar: string
  email: string
  phone: string
  gender: number
  signature: string
  role: number
  createTime: string
}

export interface Novel {
  id: number
  authorId: number
  novelName: string
  cover: string
  description: string
  categoryId: number
  categoryName: string
  tags: string
  wordCount: number
  chapterCount: number
  status: number
  isVip: number
  price: number
  clickCount: number
  collectCount: number
  subscribeCount: number
  commentCount: number
  score: number
  lastUpdateTime: string
  lastChapterName: string
}

export interface Chapter {
  id: number
  novelId: number
  chapterNum: number
  chapterName: string
  content: string
  wordCount: number
  status: number
  isVip: number
  publishTime: string
  scheduledTime: string
  clickCount: number
}

export interface Category {
  id: number
  categoryName: string
  sort: number
  status: number
}

export interface Annotation {
  id: number
  userId: number
  novelId: number
  chapterId: number
  startIndex: number
  endIndex: number
  selectedText: string
  content: string
  highlightColor: string
  type: number
  createTime: string
}

export interface ReadingHistory {
  id: number
  userId: number
  novelId: number
  chapterId: number
  chapterNum: number
  scrollPosition: number
  lastReadTime: string
}

export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

export interface PageResponse<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}
