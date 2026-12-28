export const frames = [
  ["wardrobe","Wardrobe","node_5351988511033672236"],
  ["detail","Garment Detail","node_3951415165143433518"],
  ["import","Add Garment","node_7138734686104276492"],
  ["review","Import Review","node_7464893737013317154"],
  ["processing","Garment Processing","node_16311189045792791081"],
  ["edit","Edit Garment","node_11605509062838454206"],
  ["anchors","Anchor Editor","node_2442170471509092329"],
  ["looks","Saved Looks","node_14828148336065682446"],
  ["repair","Missing Garment — Saved Look","node_2095268745401647624"],
  ["wardrobeStates","Wardrobe — UI States","node_445945030480852694"],
  ["setup","3D Garment Setup","node_4998031333916400280"],
  ["preparing","3D Processing","node_5044700390649953940"],
  ["viewer","3D Garment Viewer","node_10993571661795829559"],
  ["viewerStates","3D Viewer — UI States","node_16013501568911778283"],
  ["runway","Runway","node_13486644086169987866"],
  ["upload","Upload Runway Video","node_7426868541395134457"],
  ["analysis","Analysis Progress","node_12760200561730121066"],
  ["playback","Runway Analysis & Review","node_6321699475442568179"],
  ["runwayStates","Runway — UI States","node_14351140441917744197"],
  ["settings","Settings","node_6301145349687721263"],
  ["generalStates","Additional UI States","node_17444027152844319128"],
  ["mirror","Mirror — Garment Selection","node_12971777064148940291"],
  ["permission","Mirror — Camera Permission & Device Selection","node_13563596581076024490"],
  ["calibration","Mirror — Body Tracking Calibration","node_4433258184675818311"],
  ["live","Live Mirror","node_16595332009497295438"],
  ["mirrorStates","Mirror — UI States","node_10309099844047400706"],
  ["choose","Choose Operating Mode","node_18446338589141207312"],
  ["local","Local Setup","node_3765400259087411588"],
  ["download","Local Setup Progress","node_2752367507923917752"],
  ["hosted","Connect to Hosted Server","node_13029657169120611137"],
  ["mode","Operating Mode Settings","node_5906759110696822341"],
] as const
export type Route = typeof frames[number][0]
export const title = (route: Route) => frames.find(f => f[0] === route)![1]
export const boards = {
  wardrobeStates: ['Empty wardrobe','Loading wardrobe','No matches','Extraction failed','Needs anchors','Delete garment'],
  viewerStates: ['Loading model','Unsupported garment','Generation failed','Graphics unavailable','Missing asset'],
  runwayStates: ['No sessions','Loading sessions','Unsupported clip','Analysis failed','Expired clip','Insufficient visibility','Delete session'],
  generalStates: ['Offline','Service unavailable','Cancel processing','Discard edits','Delete all garments','Delete all videos','Saved','Connection failed'],
  mirrorStates: ['No webcam','Permission denied','Low light','Multiple people','Tracking lost','Reduced performance']
} as const
export const reviewBuild = import.meta.env?.VITE_REVIEW === 'true'
