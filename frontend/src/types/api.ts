export type Role = 'ROLE_USER' | 'ROLE_ADMIN';

export interface UserSummary {
  id: string;
  email: string;
  nickname: string;
  role: Role;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  user: UserSummary;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  nickname: string;
}

export interface CastMemberPreview {
  id: number;
  name: string;
  character: string | null;
  photo: string | null;
}

export interface FullCastMember extends CastMemberPreview {
  order: number;
}

export interface CrewMember {
  id: number;
  name: string;
  job: string;
}

export interface Director {
  id: number;
  name: string;
  photo: string | null;
}

export interface CrewData {
  directors: Director[];
  writers: CrewMember[];
  producers: CrewMember[];
  composers: CrewMember[];
  camera: CrewMember[];
}

export interface MovieSummary {
  id: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  rating: number | null;
  posterUrl: string | null;
  director: string | null;
}

export interface MovieDetails {
  id: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  posterUrl: string | null;
  trailerYoutubeId: string | null;
  rating: number | null;
  ageRating: string | null;
  director: string | null;
  collectionId: number | null;
  collectionName: string | null;
  genres: string[];
  overview: string | null;
  topCast: CastMemberPreview[];
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
}

export interface MovieCredits {
  movieId: number;
  cast: FullCastMember[];
  crew: CrewData;
}

export interface BackdropImage {
  filePath: string;
  previewUrl: string;
  fullUrl: string;
}

export interface MovieImages {
  movieId: number;
  backdrops: BackdropImage[];
}

export interface Collection {
  id: number;
  name: string;
  movies: MovieSummary[];
}

export interface PersonTopMovie {
  id: number;
  title: string;
  releaseYear: number | null;
  role: string;
}

export interface PersonDetails {
  id: number;
  name: string;
  photoUrl: string | null;
  biography: string | null;
  birthday: string | null;
  knownForDepartment: string | null;
  topMovies: PersonTopMovie[];
}

export interface PersonMovie {
  id: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  rating: number | null;
  posterUrl: string | null;
  role: string;
  userStatus: MovieListStatus | null;
  userRating: number | null;
}

export interface MovieReview {
  id: string;
  movieId: number;
  userId: string;
  authorNickname: string;
  rating: number | null;
  content: string;
  createdAt: string;
}

export type MovieListStatus = 'WATCHED' | 'WATCHING_LATER' | 'FAVORITE';

export interface UserMovieListResponse {
  interactionId: string;
  movieId: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  posterUrl: string | null;
  movieRating: number | null;
  genres: string[];
  director: string | null;
  status: MovieListStatus;
  statusLabel: string;
  userRating: number | null;
  review: string | null;
  updatedAt: string;
}

export interface UserMovieListRequest {
  movieId: number;
  status: MovieListStatus;
  rating?: number | null;
  review?: string | null;
}

export interface OnboardingGenresResponse {
  preferredGenres: string[];
  message?: string | null;
}

export interface RecommendationItem {
  id: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  rating: number | null;
  posterUrl: string | null;
  genres: string[];
  director: string | null;
  matchScore: number;
  matchReason: string;
}

export interface RecommendationResponse {
  recommendations: RecommendationItem[];
  coldStart: boolean;
}

export type DeckSource = 'ALGORITHMIC' | 'COLLECTION' | 'TOP_RATED';
export type RoomSessionStatus = 'ACTIVE' | 'FINISHED' | 'EXPIRED';
export type VoteType = 'LIKE' | 'DISLIKE';

export interface CreateRoomRequest {
  deckSource: DeckSource;
  collectionId?: number | null;
  genreFilters?: string[];
}

export interface RoomParticipant {
  participantId: string;
  userId: string;
  nickname: string;
  joinedAt: string;
}

export interface RoomSession {
  sessionId: string;
  pinCode: string;
  hostUserId: string;
  deckSource: DeckSource;
  collectionId: number | null;
  genreFilters: string[];
  status: RoomSessionStatus;
  expiresAt: string;
  participants: RoomParticipant[];
  deckSize: number;
}

export interface RoomState {
  sessionId: string;
  pinCode: string;
  hostUserId: string;
  status: RoomSessionStatus;
  deckSource: DeckSource;
  collectionId: number | null;
  genreFilters: string[];
  expiresAt: string;
  participants: RoomParticipant[];
  totalDeckSize: number;
  matchAchieved: boolean;
  matchedMovie: MovieDetails | null;
}

export interface DeckCard {
  deckMovieId: string;
  sequenceOrder: number;
  movieId: number;
  title: string;
  originalTitle: string | null;
  releaseYear: number | null;
  rating: number | null;
  posterUrl: string | null;
  trailerYoutubeId: string | null;
  director: string | null;
  genres: string[];
  overview: string | null;
  topCast: CastMemberPreview[];
  myVote: VoteType | null;
}

export interface RoomDeck {
  sessionId: string;
  pinCode: string;
  status: RoomSessionStatus;
  deckSource: DeckSource;
  collectionId: number | null;
  genreFilters: string[];
  participantCount: number;
  participants: RoomParticipant[];
  cards: DeckCard[];
}

export interface VoteRequest {
  deckMovieId: string;
  vote: VoteType;
}

export interface VoteResponse {
  voteRecorded: boolean;
  matchAchieved: boolean;
  matchedMovie: MovieDetails | null;
}

export interface RoomResult {
  sessionId: string;
  pinCode: string;
  status: RoomSessionStatus;
  matchedAt: string;
  matchedMovie: MovieDetails;
}

export interface ApiErrorBody {
  timestamp?: string;
  status: number;
  error?: string;
  code: string;
  message: string;
  path?: string;
  fieldErrors?: Record<string, string>;
}

export interface AuthSession {
  accessToken: string;
  refreshToken: string;
  user: UserSummary;
}
