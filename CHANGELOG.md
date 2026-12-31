# Changelog

## 0.1.0 (2026-12-31)


### Features

* close system ui dialogs on HOME ([#97](https://github.com/octoclonius/libreauto/issues/97)) ([7573cce](https://github.com/octoclonius/libreauto/commit/7573cce1e9ff4d0fb78cd75b31f25774e1e48744))
* default to LibreAuto's components if present ([#93](https://github.com/octoclonius/libreauto/issues/93)) ([bd7ce28](https://github.com/octoclonius/libreauto/commit/bd7ce28c09a038b7c4e7eb0713a26cc3fbfa3826))
* handle the car's phone and navigation buttons ([#111](https://github.com/octoclonius/libreauto/issues/111)) ([65a1614](https://github.com/octoclonius/libreauto/commit/65a161461bcb6fc07668a927944ec71a661deae4))
* implement the media playback status service ([#98](https://github.com/octoclonius/libreauto/issues/98)) ([e701430](https://github.com/octoclonius/libreauto/commit/e701430701ddf5480c470140e1f6fc5fb85abd0e))
* implement the phone status service ([#108](https://github.com/octoclonius/libreauto/issues/108)) ([4c9139a](https://github.com/octoclonius/libreauto/commit/4c9139a31d54f7e669818e19e2a670d0338e0cf5))
* let the car system UI report inline notification replies ([#96](https://github.com/octoclonius/libreauto/issues/96)) ([8eececa](https://github.com/octoclonius/libreauto/commit/8eececa90eb8c7a71635f8a68ba6439e4e2d5a13))
* rank the car's audio channels and configs by quality ([#99](https://github.com/octoclonius/libreauto/issues/99)) ([53f58e9](https://github.com/octoclonius/libreauto/commit/53f58e91fc9d3467ec40bea18c9014be0d748297))
* support car instrument cluster ([#116](https://github.com/octoclonius/libreauto/issues/116)) ([9b15fba](https://github.com/octoclonius/libreauto/commit/9b15fba327494b44077f545b1d07583cb37a4da2))


### Bug Fixes

* add checksums to verification metadata ([#87](https://github.com/octoclonius/libreauto/issues/87)) ([416f859](https://github.com/octoclonius/libreauto/commit/416f8595b114f468d22ea3fe6eff4fd183b65435))
* catch failed contact lookups ([#243](https://github.com/octoclonius/libreauto/issues/243)) ([77d36e8](https://github.com/octoclonius/libreauto/commit/77d36e894fcd92af4b4227e977d7ab40050e01eb))
* catch failed saves ([#242](https://github.com/octoclonius/libreauto/issues/242)) ([3a2b970](https://github.com/octoclonius/libreauto/commit/3a2b970d1e645fb5602b4ccc0e0a12df40a86955))
* clean up call access and audio pipes left behind ([#204](https://github.com/octoclonius/libreauto/issues/204)) ([bfc5168](https://github.com/octoclonius/libreauto/commit/bfc516821a4b4a52a1ddb7750a55338b88094fb9))
* close the audio pipe before waiting ([#244](https://github.com/octoclonius/libreauto/issues/244)) ([3c11431](https://github.com/octoclonius/libreauto/commit/3c11431f163e26b204f7ce493e68000e86187406))
* consolidate image rendering approach ([#266](https://github.com/octoclonius/libreauto/issues/266)) ([0a90bec](https://github.com/octoclonius/libreauto/commit/0a90beca2a1f68fb2f7fdaa6f4b9071c4cde0b04))
* correct right-to-left layouts ([#113](https://github.com/octoclonius/libreauto/issues/113)) ([04fb3ae](https://github.com/octoclonius/libreauto/commit/04fb3ae0a8d63132f6d9ae61f80361819e187916))
* correct the app close button tap registration ([#114](https://github.com/octoclonius/libreauto/issues/114)) ([11614dd](https://github.com/octoclonius/libreauto/commit/11614dd6338356614955691679590f546cd8b35d))
* correct the media playback status sent to the car ([#109](https://github.com/octoclonius/libreauto/issues/109)) ([995aeee](https://github.com/octoclonius/libreauto/commit/995aeeed4fec0e9ddd5b0ded25c19ff603998d0c))
* disconnect on impossible margins ([#248](https://github.com/octoclonius/libreauto/issues/248)) ([f05cf98](https://github.com/octoclonius/libreauto/commit/f05cf98a3fa2e960156abf276f673b5a6820f67b))
* don't treat the car system UI's own activities as apps ([#95](https://github.com/octoclonius/libreauto/issues/95)) ([4491407](https://github.com/octoclonius/libreauto/commit/44914074608b065dc7ca2620e36e010ff29645e0))
* draw app icons at higher quality ([#260](https://github.com/octoclonius/libreauto/issues/260)) ([5321b83](https://github.com/octoclonius/libreauto/commit/5321b8320bec76a8ee9279a1d77bdc836d957af3))
* end the audio stream when its pipe ends ([#200](https://github.com/octoclonius/libreauto/issues/200)) ([803bd58](https://github.com/octoclonius/libreauto/commit/803bd58e399cd6650e1f9a0a52f8db2fe093b0d3))
* end the session when a component changes ([#195](https://github.com/octoclonius/libreauto/issues/195)) ([15329f9](https://github.com/octoclonius/libreauto/commit/15329f9d00bc46c7c57362ca7e754ffc32b612fd))
* get the system UI's insets asynchronously ([#246](https://github.com/octoclonius/libreauto/issues/246)) ([6eaea87](https://github.com/octoclonius/libreauto/commit/6eaea877db0e7fa8cd67de984aad374478449bf4))
* handle car screen size updates ([#112](https://github.com/octoclonius/libreauto/issues/112)) ([9c014fb](https://github.com/octoclonius/libreauto/commit/9c014fb3cf9cf509e6f2a504b6d9a18a41db1792))
* handle certain car notifications ([#128](https://github.com/octoclonius/libreauto/issues/128)) ([7fb2715](https://github.com/octoclonius/libreauto/commit/7fb27156f47cd9b66e5317731c73f6de50859951))
* handle component choices like Android roles ([#194](https://github.com/octoclonius/libreauto/issues/194)) ([80299c4](https://github.com/octoclonius/libreauto/commit/80299c409d395685931d874fd15d507a0bd1b601))
* hide heads-ups while quick settings are open ([#177](https://github.com/octoclonius/libreauto/issues/177)) ([9592a9a](https://github.com/octoclonius/libreauto/commit/9592a9a717b86547699942a4e8990a21eeff6363))
* hide notifications and quick settings while an app is pinned ([#134](https://github.com/octoclonius/libreauto/issues/134)) ([390dea5](https://github.com/octoclonius/libreauto/commit/390dea525b339cfbbb363705fb1cc78ce2661a11))
* interrupt touch scrolling before resetting position ([#193](https://github.com/octoclonius/libreauto/issues/193)) ([02a72f2](https://github.com/octoclonius/libreauto/commit/02a72f2bf82b3112d79aa52735f0c20f63d5aadf))
* keep car apps when the launcher is removed ([#214](https://github.com/octoclonius/libreauto/issues/214)) ([f1c1ef4](https://github.com/octoclonius/libreauto/commit/f1c1ef45a1b2cf81af8e770a0d28ba76d6a6d2c6))
* keep media resume until audio is diverted ([#212](https://github.com/octoclonius/libreauto/issues/212)) ([85737aa](https://github.com/octoclonius/libreauto/commit/85737aa7f2f8efdf773fff4c6509a2b6b6365392))
* keep music paused when unplugging mid-prompt ([#219](https://github.com/octoclonius/libreauto/issues/219)) ([1b8b3b2](https://github.com/octoclonius/libreauto/commit/1b8b3b21978afb6b49236fa3a97d3a78922bbe81))
* keep system dialogs off the rail ([#123](https://github.com/octoclonius/libreauto/issues/123)) ([dc8ec88](https://github.com/octoclonius/libreauto/commit/dc8ec88a4b68b7dfd5b953c1ca47ce494188d6ac))
* keep the home unchanged when a drag is interrupted ([#223](https://github.com/octoclonius/libreauto/issues/223)) ([419873e](https://github.com/octoclonius/libreauto/commit/419873eed74c11b650b18f8d4b6027819d9c6ebc))
* keep the launcher and system UI connected ([#261](https://github.com/octoclonius/libreauto/issues/261)) ([7224d09](https://github.com/octoclonius/libreauto/commit/7224d097dddccbaa348f662fbb3f8726db9a9226))
* keep the mobile data tile up to date ([#221](https://github.com/octoclonius/libreauto/issues/221)) ([419a416](https://github.com/octoclonius/libreauto/commit/419a4169392121619ecb40142cf58099268da0d3))
* keep the rail inside the car's insets ([#101](https://github.com/octoclonius/libreauto/issues/101)) ([63468f3](https://github.com/octoclonius/libreauto/commit/63468f3247ef27054058a4710c37818366fac926))
* let system UI see all app icons ([#119](https://github.com/octoclonius/libreauto/issues/119)) ([90f3b71](https://github.com/octoclonius/libreauto/commit/90f3b71c4357c198a01f95a1bcc840985d39f1ae))
* make DND tile work on Android 17.2 ([#131](https://github.com/octoclonius/libreauto/issues/131)) ([e4e60fd](https://github.com/octoclonius/libreauto/commit/e4e60fd707770e94cbaac38560b5fa2314586d04))
* open right settings page from quick settings ([#132](https://github.com/octoclonius/libreauto/issues/132)) ([f3a53a6](https://github.com/octoclonius/libreauto/commit/f3a53a6506b9acae305d0ba0a60e1f49ab98f958))
* ping car during the whole connection ([#196](https://github.com/octoclonius/libreauto/issues/196)) ([1446a3f](https://github.com/octoclonius/libreauto/commit/1446a3f75e972cde407ce0cb4cc1c46ebc3d0fda))
* process car buttons on release ([#82](https://github.com/octoclonius/libreauto/issues/82)) ([eb99016](https://github.com/octoclonius/libreauto/commit/eb990168db40e6abe95d71d7b88e633eece18f11))
* pull mute state from Telecom ([#190](https://github.com/octoclonius/libreauto/issues/190)) ([1cdb2bc](https://github.com/octoclonius/libreauto/commit/1cdb2bcb2f1d1944f888e348c4919772233595e0))
* release surfaces after use ([#211](https://github.com/octoclonius/libreauto/issues/211)) ([2b31ecf](https://github.com/octoclonius/libreauto/commit/2b31ecf63bfcf15893bd8205955d7b12f7e75d7f))
* remove archived apps from launcher ([#265](https://github.com/octoclonius/libreauto/issues/265)) ([f7bb150](https://github.com/octoclonius/libreauto/commit/f7bb150eb867ed032412a6fa3a50d5ed026ad989))
* reopen apps where you left them ([#124](https://github.com/octoclonius/libreauto/issues/124)) ([4c077f3](https://github.com/octoclonius/libreauto/commit/4c077f35ac8879651ab0d7da815ed87bac770cae))
* require the auth complete and media setup statuses ([#81](https://github.com/octoclonius/libreauto/issues/81)) ([b34d762](https://github.com/octoclonius/libreauto/commit/b34d762a67b9602dab2085fddf08dc2cf1cdef56))
* restart a failed encoder ([#251](https://github.com/octoclonius/libreauto/issues/251)) ([0aecab4](https://github.com/octoclonius/libreauto/commit/0aecab42848f1e5e86253356cc877db69db1d2c3))
* restart the privileged service when it dies ([#237](https://github.com/octoclonius/libreauto/issues/237)) ([7598a5b](https://github.com/octoclonius/libreauto/commit/7598a5b95ce4e71803b24a0208fe460560c47c62))
* send the metadata of every new track to the car ([#102](https://github.com/octoclonius/libreauto/issues/102)) ([d215931](https://github.com/octoclonius/libreauto/commit/d2159318b50d01b8efec80c454d06d0539e8a40e))
* show apps opened with car buttons ([#135](https://github.com/octoclonius/libreauto/issues/135)) ([a96e835](https://github.com/octoclonius/libreauto/commit/a96e83529e461c84dbe7d4b252e9121d189e6081))
* show notifications once access is allowed ([#220](https://github.com/octoclonius/libreauto/issues/220)) ([77e8461](https://github.com/octoclonius/libreauto/commit/77e846134a138c7af2fdc03fec80dfc986bab7e8))
* stop clearing new notifications after a swipe ([#217](https://github.com/octoclonius/libreauto/issues/217)) ([30ee988](https://github.com/octoclonius/libreauto/commit/30ee988d7a514bc487ff4ab875afd6bd1de7a480))
* stop cluster from pulling apps from main display ([#126](https://github.com/octoclonius/libreauto/issues/126)) ([43b3ec2](https://github.com/octoclonius/libreauto/commit/43b3ec2217f72f9976644645133f009f78083bed))
* stop cluster from staying black after closing an app ([#129](https://github.com/octoclonius/libreauto/issues/129)) ([2b03745](https://github.com/octoclonius/libreauto/commit/2b03745d61ed0559903dbf52ebdb62d17f1a55de))
* stop stacking apps on the car display ([#115](https://github.com/octoclonius/libreauto/issues/115)) ([a2478a4](https://github.com/octoclonius/libreauto/commit/a2478a44a7d59b29445df7a5d2f23b6d52a0a959))
* stop touches from getting stuck when panels close ([#137](https://github.com/octoclonius/libreauto/issues/137)) ([1dec6ab](https://github.com/octoclonius/libreauto/commit/1dec6ab368eefdd4135d6292ff97882477f59a21))
* support Android's new association command ([#175](https://github.com/octoclonius/libreauto/issues/175)) ([5e5b19b](https://github.com/octoclonius/libreauto/commit/5e5b19b4e212064ec42649005e0acb9b5b28ac0a))
* track permissions with AppOps ([#191](https://github.com/octoclonius/libreauto/issues/191)) ([92858ec](https://github.com/octoclonius/libreauto/commit/92858eca42cf61e75c6a33df97d9690175a41f10))
* treat car call UI like an app window ([#122](https://github.com/octoclonius/libreauto/issues/122)) ([24adcbc](https://github.com/octoclonius/libreauto/commit/24adcbc1a53e5036419411ad1734afca939cc474))
* unbind after a refused connection ([#255](https://github.com/octoclonius/libreauto/issues/255)) ([279caad](https://github.com/octoclonius/libreauto/commit/279caad0f2676f5d671a04d18894a9673902e052))
* update app names when the language changes ([#222](https://github.com/octoclonius/libreauto/issues/222)) ([23071f9](https://github.com/octoclonius/libreauto/commit/23071f93fc69d309c7cc584939d50a210188b725))
* wait for hands-free access without blocking ([#257](https://github.com/octoclonius/libreauto/issues/257)) ([fcf6343](https://github.com/octoclonius/libreauto/commit/fcf63439b637682092bde3dffe013b64e465b77d))


### Performance Improvements

* exclude unused release files ([#74](https://github.com/octoclonius/libreauto/issues/74)) ([733d768](https://github.com/octoclonius/libreauto/commit/733d7688f916214fa72ad4a62d7c4d2e04d02562))
* save finished app icons ([#263](https://github.com/octoclonius/libreauto/issues/263)) ([4f04cd9](https://github.com/octoclonius/libreauto/commit/4f04cd9c72c37f48c4af14cd628e75e660ffa57a))
* shrink and optimize LibreAuto's own code with R8 ([#73](https://github.com/octoclonius/libreauto/issues/73)) ([dd6febc](https://github.com/octoclonius/libreauto/commit/dd6febcf99451e58fe136ab197e436b705ed8c52))


### Dependencies

* bump androidx.annotation:annotation from 1.9.1 to 1.11.0 ([#66](https://github.com/octoclonius/libreauto/issues/66)) ([be43ff9](https://github.com/octoclonius/libreauto/commit/be43ff9b6c58ca3ef061332c96773afdfa58243d))
* bump androidx.core:core-ktx from 1.19.1 to 1.20.0 ([#104](https://github.com/octoclonius/libreauto/issues/104)) ([22ddae3](https://github.com/octoclonius/libreauto/commit/22ddae3a9301e8e7d272db7acead9d4fd8c91e75))
* bump com.googlecode.libphonenumber:geocoder from 3.45 to 3.46 ([#105](https://github.com/octoclonius/libreauto/issues/105)) ([f9bec3a](https://github.com/octoclonius/libreauto/commit/f9bec3af5df5ddf7dd89154f5c8f5317b9666b54))
