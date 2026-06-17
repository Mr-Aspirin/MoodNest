import unittest

from app.chains.context.mood_context import MoodAnalysisInput
from app.services.mood_analysis_service import MoodAnalysisService


class MoodAnalysisFallbackTests(unittest.TestCase):
    def build_payload(self, score: int, tags: list[str] | None = None) -> MoodAnalysisInput:
        return MoodAnalysisInput(
            content="test",
            mood_score=score,
            emotion_tags=tags or [],
            history_context=[],
            history_summary="",
        )

    def test_low_score_maps_to_negative_emotion_and_high_intensity(self) -> None:
        result = MoodAnalysisService._fallback_analysis(self.build_payload(2))
        self.assertEqual(result.primary_emotion, "难受")
        self.assertEqual(result.intensity, "高")

    def test_middle_score_maps_to_calm_emotion_and_low_intensity(self) -> None:
        result = MoodAnalysisService._fallback_analysis(self.build_payload(6))
        self.assertEqual(result.primary_emotion, "平静")
        self.assertEqual(result.intensity, "低")

    def test_high_score_maps_to_positive_emotion_and_high_intensity(self) -> None:
        result = MoodAnalysisService._fallback_analysis(self.build_payload(9))
        self.assertEqual(result.primary_emotion, "开心")
        self.assertEqual(result.intensity, "高")

    def test_first_tag_stays_as_primary_emotion(self) -> None:
        result = MoodAnalysisService._fallback_analysis(self.build_payload(5, ["焦虑", "疲惫"]))
        self.assertEqual(result.primary_emotion, "焦虑")
        self.assertEqual(result.intensity, "低")


if __name__ == "__main__":
    unittest.main()
